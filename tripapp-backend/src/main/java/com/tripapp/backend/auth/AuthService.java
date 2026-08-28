package com.tripapp.backend.auth;

import com.tripapp.backend.users.UserOperationResult;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;

/**
 * AuthService is a generic interface that defines the contract for authentication-related operations.
 * It provides methods for creating authorization exchanges, retrieving ID tokens, registering users,
 * and handling OAuth methods.
 *
 * @param <T> The type of the request object of Apple/Google
 * @author Volkan Bayrak
 * @see AbstractAuthService
 */
public interface AuthService<T> {

	/**
	 * Creates an OAuth2 authorization exchange based on the provided request.
	 *
	 * @param request {@link GoogleLoginRequest} and {@link AppleLoginRequest} carries data to create the authorization exchange.
	 * @return An instance of OAuth2AuthorizationExchange representing the authorization exchange.
	 */
	OAuth2AuthorizationExchange createAuthorizationExchange(T request);

	/**
	 * Retrieves an ID token from the given OAuth2 authorization exchange.
	 *
	 * @param exchange The OAuth2AuthorizationExchange containing the authorization details {@code request} and {@code response}.
	 * @return A string representing the ID token.
	 */
	String retrieveIdToken(OAuth2AuthorizationExchange exchange);

	/**
	 * Registers a new user based on the provided Apple/Google login request.
	 *
	 * @param request {@link GoogleLoginRequest} and {@link AppleLoginRequest} carries data to create the new user or returns
	 * the existing one.
	 * @return A UserOperationResult indicating the outcome of the registration process. If the user is new, it will return true and
	 * the dto of the user. If It is false, it will carry the registered user's data.
	 */
	UserOperationResult registerUser(T request);

	/**
	 * Handles an OAuth method for the Social providers we're using. This is a controller method that contains business logic.
	 * Produces access and refresh token to send.
	 * @param request {@link GoogleLoginRequest} and {@link AppleLoginRequest} carries the data to business logic to process.
	 * @return A ResponseEntity representing the result of the operation. Access token on the header and refresh token in the JSON body.
	 */
	ResponseEntity<?> handleOauthMethod(T request);
}
