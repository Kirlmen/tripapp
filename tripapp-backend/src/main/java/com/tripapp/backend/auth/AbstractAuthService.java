package com.tripapp.backend.auth;

import com.tripapp.backend.auth.exceptions.AuthProviderException;
import com.tripapp.backend.auth.exceptions.IdTokenDecoderException;
import com.tripapp.backend.auth.exceptions.IdTokenValidationException;
import com.tripapp.backend.auth.exceptions.ProviderExchangeException;
import com.tripapp.backend.shared.constants.ResponseConstants;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.users.UserOperationResult;
import com.tripapp.backend.users.UserService;
import com.tripapp.backend.users.UsersDto;
import com.tripapp.backend.users.exceptions.UserRegisterException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.HexFormat;
import java.util.Objects;

import static com.tripapp.backend.auth.TokenService.generateSHA256Hash;


/**
 * An Abstract class to use as a blueprint of {@linkplain AuthService} for Apple/Google to implement individually.
 * @param <T> {@linkplain AppleAuthService} and {@linkplain GoogleAuthService}
 */
@RequiredArgsConstructor
@Slf4j
public abstract class AbstractAuthService<T> implements AuthService<T> {

	protected final OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> accessTokenResponseClient;
	protected final TokenService tokenService;
	protected final UserService userService;

	/**
	 * Returns the JWT decoder specific to the OAuth provider.
	 * Each provider (Google, Apple) has its own decoder configuration.
	 *
	 * @return JwtDecoder configured for the specific OAuth provider
	 */
	protected abstract JwtDecoder getJwtDecoder();

	/**
	 * Returns the client registration for the specific OAuth provider.
	 * Contains provider-specific configuration like client ID, secret, and endpoints.
	 *
	 * @return ClientRegistration for the OAuth provider
	 */
	protected abstract ClientRegistration getClientRegistration();

	/**
	 * Extracts user data from the request and JWT claims.
	 * Each provider may have different claim structures, so this is implemented per provider.
	 *
	 * @param request the original login request containing provider-specific data
	 * @param jwt the decoded JWT token containing user claims
	 * @return UsersDto containing extracted user information
	 */
	protected abstract UsersDto validateUserData(T request, Jwt jwt);


	@Override
	public String retrieveIdToken(OAuth2AuthorizationExchange exchange) {
		OAuth2AuthorizationCodeGrantRequest grantRequest = new OAuth2AuthorizationCodeGrantRequest(
				getClientRegistration(), exchange
		);

		if (accessTokenResponseClient == null) {
			throw new AuthProviderException(ErrorCode.AUTH_PROVIDER_ERROR, "ResponseClient is null.");
		}

		OAuth2AccessTokenResponse tokenResponse = null;

		try {
			tokenResponse = accessTokenResponseClient.getTokenResponse(grantRequest);
		} catch (OAuth2AuthorizationException auth2Ex) {
			throw new ProviderExchangeException(ErrorCode.AUTH_PROVIDER_EXCHANGE, auth2Ex.getMessage());
		} catch (Exception e) {
			ProviderExchangeException ex = new ProviderExchangeException(ErrorCode.AUTH_PROVIDER_EXCHANGE, e.getMessage());
			ex.initCause(e.getCause());
			throw ex;
		}

		Object responseObj = tokenResponse.getAdditionalParameters().get("id_token");
		if (responseObj == null) {
			throw new IdTokenDecoderException(ErrorCode.IDTOKEN_DECODING_FAILED);
		}
		String idToken = responseObj.toString();
		log.info("client: {}, id token: [{}]", getClientRegistration().getClientName(), idToken);
		if (idToken.isEmpty()) {
			throw new IdTokenDecoderException(ErrorCode.IDTOKEN_NULL);
		}

		return idToken;
	}

	@Override
	public UserOperationResult registerUser(T request) {
		String idToken = retrieveIdToken(createAuthorizationExchange(request));

		final Jwt jwt;
		try {
			jwt = getJwtDecoder().decode(idToken);
		} catch (JwtException e) {
			throw new IdTokenValidationException( ErrorCode.IDTOKEN_VALIDATION_FAILED,getClientRegistration().getClientName(), e.getMessage());
		} catch (Exception e) {
			IdTokenDecoderException ex = new IdTokenDecoderException(ErrorCode.IDTOKEN_VALIDATION_FAILED, getClientRegistration().getClientName(), "decoding");
			ex.initCause(e.getCause());
			throw ex;
		}
		log.info("ID Token claims: sub={}, name={}, email={}", jwt.getSubject(), jwt.getClaim("name"), jwt.getClaim("email"));

		if(Objects.equals(getClientRegistration().getClientName(), AuthConstants.CLIENT_NAME_APPLE)){
			if(!validateNonce((AppleLoginRequest) request,jwt)){
				throw new IdTokenValidationException(ErrorCode.IDTOKEN_VALIDATION_FAILED, AuthConstants.CLIENT_NAME_APPLE, "nonce is not matched.");
			}
		}

		UsersDto users = validateUserData(request, jwt);
		log.info("userdata in auth service: {}", users.toString());
		return userService.createUser(users);
	}

	@Override
	public ResponseEntity<?> handleOauthMethod(T request) {
		UserOperationResult result = this.registerUser(request);//returns the same if the user already registered.

		if (result.getUserDto().getProviderId() == null) {
			throw new UserRegisterException(ErrorCode.USER_REGISTER_FAILED, "savedUser's providerId is null. Check if registered.");
		}

		String accessToken = tokenService.generateAccessToken(result.getUserDto());
		String refreshToken = tokenService.generateRefreshToken(result.getUserDto().getProviderId()).getNewToken();

		if (result.isNewUser()) {
			return ResponseEntity
					.status(HttpStatus.CREATED)
					.header(AuthConstants.JWT_HEADER_NAME, "Bearer " + accessToken)
					.body(new ResponseRefreshTokenDto(
							ResponseConstants.MESSAGE_201,
							ResponseConstants.STATUS_201,
							refreshToken));
		} else {
			return ResponseEntity
					.status(HttpStatus.OK)
					.header(AuthConstants.JWT_HEADER_NAME, "Bearer " + accessToken)
					.body(new ResponseRefreshTokenDto(
							ResponseConstants.MESSAGE_200,
							ResponseConstants.STATUS_200,
							refreshToken));
		}
	}

	/**
	 * Used to validate Apple's ID Token {@code nonce} claim. Our native app starts the flow
	 * with a rawNonce and after hashing it, sends to Apple auth server.
	 * <p>
	 * We receive raw nonce from the frontend device and hash it. Compare the value. If it's matching or not.
	 * @param request {@linkplain AppleLoginRequest} to read the {@code rawNonce} in the request.
	 * @param jwt Jwt token carries the ID Token of Apple.
	 * @return {@code true} if validated, {@code false} if it's not matched.
	 */
	private boolean validateNonce(AppleLoginRequest request, Jwt jwt) {
		String rawNonce = request.nonce();
		byte[] nonceHash = generateSHA256Hash(rawNonce);
		String encodedNonce = HexFormat.of().formatHex(nonceHash);

		String tokenNonce = jwt.getClaimAsString("nonce");
		log.info("rawNonce: {} encodedNonce: {} tokenNonce: {}", rawNonce, encodedNonce, tokenNonce);

		return encodedNonce.equals(tokenNonce);
	}

}
