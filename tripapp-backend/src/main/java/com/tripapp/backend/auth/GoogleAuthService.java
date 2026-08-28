package com.tripapp.backend.auth;

import com.tripapp.backend.auth.exceptions.IdTokenValidationException;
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
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

/**
 * Service responsible for handling Google OAuth2 authentication flow.
 * <p>
 * This service extends AbstractAuthService and implements Google-specific authentication logic.
 * <p>
 * It handles the OAuth2 authorization code flow, extracts user information from Google ID tokens,
 * and creates authorization exchanges required for the authentication process.
 * @author Volkan Bayrak
 * @see AbstractAuthService
 * @see AuthService
 */
@Slf4j
@Service
class GoogleAuthService extends AbstractAuthService<GoogleLoginRequest> {

	private final JwtDecoder jwtDecoder;
	private final ClientRegistration googleClientRegistration;

	public GoogleAuthService(@Qualifier("googleClientRegistration") ClientRegistration googleClientRegistration,
	                         @Qualifier("googleJwtDecoder") JwtDecoder jwtDecoder,
	                         @Qualifier("defaultResponseClient") OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> accessTokenResponseClient,
	                         TokenService tokenService,
	                         UserService userService) {
		super(accessTokenResponseClient, tokenService, userService);
		this.googleClientRegistration = googleClientRegistration;
		this.jwtDecoder = jwtDecoder;
	}

	@Override
	protected JwtDecoder getJwtDecoder() {
		return jwtDecoder;
	}

	@Override
	protected ClientRegistration getClientRegistration() {
		return googleClientRegistration;
	}

	/**
	 * Reads and validates extracted user data from the OIDC Token of Google.
	 * <p>
	 * This is a validation method.
	 * If {@code name} claim is empty, we pass it as {@linkplain AuthConstants#ANONYMOUS_USER_NAME}
	 * <p>
	 * @param request the original login request containing provider-specific data
	 * @param jwt the decoded JWT token containing user claims
	 * @return UserDto object that will use to register the user with extracted data.
	 */
	@Override
	protected UsersDto validateUserData(GoogleLoginRequest request, Jwt jwt) {
		return new UsersDto(
				String.valueOf(Optional.ofNullable(jwt.getClaimAsString("email")).orElseThrow(
						() -> new IdTokenValidationException(
								ErrorCode.IDTOKEN_VALIDATION_FAILED,getClientRegistration().getClientName(), "idToken's email is empty.")
				)),
				jwt.getClaimAsString("name") != null ? jwt.getClaimAsString("name") : AuthConstants.ANONYMOUS_USER_NAME,
				request.provider(),
				String.valueOf(Optional.ofNullable(jwt.getSubject()).orElseThrow(
						() -> new IdTokenValidationException(
								ErrorCode.IDTOKEN_VALIDATION_FAILED,getClientRegistration().getClientName(), "idToken's subject is empty.")
				))
		);
	}

	public OAuth2AuthorizationExchange createAuthorizationExchange(GoogleLoginRequest request) {
		//it's for the spring security context, not an actual request.
		OAuth2AuthorizationRequest googleRequest = OAuth2AuthorizationRequest
				.authorizationCode()
				.clientId(googleClientRegistration.getClientId())
				.scopes(googleClientRegistration.getScopes())
				.redirectUri(googleClientRegistration.getRedirectUri())
				.authorizationUri(googleClientRegistration.getProviderDetails().getAuthorizationUri())
				.attributes(Map.of(
						PkceParameterNames.CODE_VERIFIER, request.codeVerifier()))
				.build();


		OAuth2AuthorizationResponse googleResponse = OAuth2AuthorizationResponse
				.success(request.authorizationCode())
				.redirectUri(googleClientRegistration.getRedirectUri())
				.state(request.state())
				.build();

		return new OAuth2AuthorizationExchange(
				googleRequest, googleResponse
		);

	}

}
