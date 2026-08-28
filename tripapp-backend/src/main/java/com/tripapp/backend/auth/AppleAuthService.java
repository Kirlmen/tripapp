package com.tripapp.backend.auth;

import com.tripapp.backend.auth.exceptions.IdTokenExtractException;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.users.UserService;
import com.tripapp.backend.users.UsersDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Service responsible for handling Apple OAuth2 authentication flow.
 * <p>
 * This service extends AbstractAuthService and implements Apple-specific authentication logic.
 * <p>
 * It handles the OAuth2 authorization code flow, extracts user information from Apple ID tokens,
 * and creates authorization exchanges required for the authentication process.
 * @author Volkan Bayrak
 * @see AbstractAuthService
 * @see AuthService
 */
@Slf4j
@Service
public class AppleAuthService extends AbstractAuthService<AppleLoginRequest> {
	private final JwtDecoder jwtDecoder;
	private final ClientRegistration appleClientRegistration;

	public AppleAuthService(@Qualifier(AuthConstants.APPLE_RESPONSE_CLIENT) OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> accessTokenResponseClient,
	                        @Qualifier("appleClientRegistration") ClientRegistration appleClientRegistration,
	                        @Qualifier("appleJwtDecoder") JwtDecoder jwtDecoder,
	                        TokenService tokenService,
	                        UserService userService) {
		super(accessTokenResponseClient, tokenService, userService);
		this.appleClientRegistration = appleClientRegistration;
		this.jwtDecoder = jwtDecoder;
	}

	@Override
	protected JwtDecoder getJwtDecoder() {
		return jwtDecoder;
	}

	@Override
	protected ClientRegistration getClientRegistration() {
		return appleClientRegistration;
	}

	/**
	 * Reads and validates extracted user data from the OIDC Token of Apple.
	 * <p>
	 * This is a validation method.
	 * Apple token might contain an {@code email} and unlikely to contain {@code name} claim.
	 * If {@code name} not exists, changed to null. SQL will not change the data if it's null.
	 * <p>
	 * Apple's email and name data comes within the first request's response in JSON Body.
	 * @param request the original login request containing provider-specific data
	 * @param jwt the decoded JWT token containing user claims
	 * @return UserDto object that will use to register the user with extracted data.
	 */
	@Override
	protected UsersDto validateUserData(AppleLoginRequest request, Jwt jwt) {
		String email;

		if(request.requestUserInfo() != null){
			email = (request.requestUserInfo().email() != null) ? request.requestUserInfo().email() : jwt.getClaimAsString("email");
		}else {
			email = jwt.getClaimAsString("email");
		}

		return new UsersDto(
				Optional.ofNullable(email).orElseThrow(
						()-> new IdTokenExtractException(
								ErrorCode.APPLE_IDTOKEN_EXTRACTION_FAILED, "email couldn't extracted from request/idToken.")),
				(request.requestUserInfo() != null) ? request.requestUserInfo().name() : null,
				request.provider(),
				Optional.ofNullable(jwt.getSubject()).orElseThrow(
						() -> new IdTokenExtractException(
								ErrorCode.APPLE_IDTOKEN_EXTRACTION_FAILED, AuthConstants.CLIENT_NAME_APPLE + " jwt subject couldn't extracted.")
				)
		);
	}


	/**
	 * Creates an OAuth2AuthorizationExchange instance using an Apple login request.
	 * <p>
	 * This method constructs an OAuth2AuthorizationRequest and an OAuth2AuthorizationResponse
	 * for the given AppleLoginRequest and combines them into an OAuth2AuthorizationExchange.
	 * <p></p>
	 * @param request the AppleLoginRequest containing the authorization code and state
	 * @return an OAuth2AuthorizationExchange combining the constructed OAuth2AuthorizationRequest
	 *         and OAuth2AuthorizationResponse
	 */
	public OAuth2AuthorizationExchange createAuthorizationExchange(AppleLoginRequest request) {

		//it's for the spring security context, not an actual request.
		OAuth2AuthorizationRequest appleRequest = OAuth2AuthorizationRequest
				.authorizationCode()
				.clientId(appleClientRegistration.getClientId())
				.scopes(appleClientRegistration.getScopes())
				.redirectUri(appleClientRegistration.getRedirectUri())
				.authorizationUri(appleClientRegistration.getProviderDetails().getAuthorizationUri())
				.build();


		OAuth2AuthorizationResponse appleResponse = OAuth2AuthorizationResponse
				.success(request.authorizationCode())
				.state(request.state())
				.redirectUri(appleClientRegistration.getRedirectUri())
				.build();

		return new OAuth2AuthorizationExchange(
				appleRequest, appleResponse
		);

	}


}
