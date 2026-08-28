package com.tripapp.backend.auth;

import com.tripapp.backend.shared.constants.ResponseConstants;
import com.tripapp.backend.shared.dto.ErrorResponseDto;
import com.tripapp.backend.shared.dto.ResponseDto;
import com.tripapp.backend.users.UserService;
import com.tripapp.backend.users.UsersDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


/**
 * Authentication endpoints with prefix {@code /api/auth}
 * @author Volkan Bayrak
 */
@Slf4j
@RestController
@RequestMapping(value = "/api/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Validated
@Tag(name = "Authentication", description = "Authentication and authorization endpoints for OAuth2 providers (Google, Apple) and user onboarding")
class AuthController {

	private final AuthService<GoogleLoginRequest> googleAuthService;
	private final AuthService<AppleLoginRequest> appleAuthService;
	private final TokenService tokenService;
	private final UserService userService;



	@Operation(
		summary = "Google OAuth Authentication",
		description = "Authenticates user using Google OAuth2 authorization code flow with PKCE",
		tags = {"Authentication"},
		parameters = {
			@Parameter(ref = "#/components/parameters/X-Tripapp-Version"),
			@Parameter(ref = "#/components/parameters/X-Tripapp-Nonce"),
			@Parameter(ref = "#/components/parameters/Accept-Language")
		}
	)
	@ApiResponses(value = {
		@ApiResponse(
			responseCode = "200",
			description = "Authentication successful",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ResponseAccessRefreshDto.class),
				examples = @ExampleObject(
					name = "Successful authentication",
					value = """
						{
						  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
						  "refreshToken": "abcdef1234567890..."
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "400",
			description = "Invalid request parameters or validation errors",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = {
					@ExampleObject(
						name = "Validation error",
						value = """
							{
							  "apiPath": "uri=/api/auth/google",
							  "httpStatus": 400,
							  "errorCode": "VALIDATION_ERROR",
							  "errorMessage": "Validation failed for request parameters",
							  "errorTime": "2025-10-02T14:30:45.123",
							  "fieldErrors": [
							    {
							      "field": "authorizationCode",
							      "rejectedValue": "invalid_code",
							      "message": "invalid authcode pattern."
							    }
							  ]
							}
							"""
					),
					@ExampleObject(
						name = "Invalid authorization code",
						value = """
							{
							  "apiPath": "uri=/api/auth/google",
							  "httpStatus": 400,
							  "errorCode": "INVALID_AUTH_CODE",
							  "errorMessage": "The provided authorization code is invalid or expired",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					)
				}
			)
		),
		@ApiResponse(
			responseCode = "401",
			description = "Authentication failed or header validation failed",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = {
					@ExampleObject(
						name = "Authentication failed",
						value = """
							{
							  "apiPath": "uri=/api/auth/google",
							  "httpStatus": 401,
							  "errorCode": "AUTH_FAILED",
							  "errorMessage": "Unable to authenticate user with Google",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					),
					@ExampleObject(
						name = "Missing security headers",
						value = """
							{
							  "apiPath": "uri=/api/auth/google",
							  "httpStatus": 401,
							  "errorCode": "CUSTOM_HEADER_ERROR",
							  "errorMessage": "Version header is blank.",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					),
					@ExampleObject(
						name = "Invalid version format",
						value = """
							{
							  "apiPath": "uri=/api/auth/google",
							  "httpStatus": 401,
							  "errorCode": "INVALID_APP_VERSION",
							  "errorMessage": "Application version format is invalid",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					),
					@ExampleObject(
						name = "Invalid nonce format",
						value = """
							{
							  "apiPath": "uri=/api/auth/google",
							  "httpStatus": 401,
							  "errorCode": "CUSTOM_HEADER_ERROR",
							  "errorMessage": "Invalid nonce format. Expected: timestamp:uuid",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					),
					@ExampleObject(
						name = "Nonce replay attack",
						value = """
							{
							  "apiPath": "uri=/api/auth/google",
							  "httpStatus": 401,
							  "errorCode": "CUSTOM_HEADER_ERROR",
							  "errorMessage": "Nonce already used - potential replay attack",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					)
				}
			)
		),
		@ApiResponse(
			responseCode = "409",
			description = "User already registered",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ResponseDto.class),
				examples = @ExampleObject(
					name = "User already exists",
					value = """
						{
						  "statusMsg": "Conflict occurred. User already registered.",
						  "statusCode": "409"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "429",
			description = "Rate limit exceeded",
		 content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(type = "object"),
				examples = @ExampleObject(
					name = "Rate limit exceeded",
					value = """
						{
						  "error": "Rate limit exceeded"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "500",
			description = "Internal server error",
		 content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Internal server error",
					value = """
						{
						  "apiPath": "uri=/api/auth/google",
						  "httpStatus": 500,
						  "errorCode": "INTERNAL_ERROR",
						  "errorMessage": "An error occurred. Please try again or contact Dev team",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		)
	})
	@PostMapping("/google")
	ResponseEntity<?> oauthGoogleRegister(@Valid @RequestBody GoogleLoginRequest request) {
		return googleAuthService.handleOauthMethod(request);
	}

	@Operation(
		summary = "Apple OAuth Authentication",
		description = "Authenticates user using Apple Sign-In authorization code flow",
		tags = {"Authentication"},
		parameters = {
			@Parameter(ref = "#/components/parameters/X-Tripapp-Version"),
			@Parameter(ref = "#/components/parameters/X-Tripapp-Nonce"),
			@Parameter(ref = "#/components/parameters/Accept-Language")
		}
	)
	@ApiResponses(value = {
		@ApiResponse(
			responseCode = "200",
			description = "Authentication successful",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ResponseAccessRefreshDto.class),
				examples = @ExampleObject(
					name = "Successful authentication",
					value = """
						{
						  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
						  "refreshToken": "abcdef1234567890..."
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "400",
			description = "Invalid request parameters or validation errors",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = {
					@ExampleObject(
						name = "Validation error - Invalid nonce",
						value = """
							{
							  "apiPath": "uri=/api/auth/apple",
							  "httpStatus": 400,
							  "errorCode": "VALIDATION_ERROR",
							  "errorMessage": "Validation failed for request parameters",
							  "errorTime": "2025-10-02T14:30:45.123",
							  "fieldErrors": [
							    {
							      "field": "nonce",
							      "rejectedValue": "short",
							      "message": "nonce must be between 32 and 64 characters."
							    }
							  ]
							}
							"""
					),
					@ExampleObject(
						name = "Invalid authorization code",
						value = """
							{
							  "apiPath": "uri=/api/auth/apple",
							  "httpStatus": 400,
							  "errorCode": "INVALID_AUTH_CODE",
							  "errorMessage": "The provided Apple authorization code is invalid or expired",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					)
				}
			)
		),
		@ApiResponse(
			responseCode = "401",
			description = "Authentication failed",
		 content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Authentication failed",
					value = """
						{
						  "apiPath": "uri=/api/auth/apple",
						  "httpStatus": 401,
						  "errorCode": "AUTH_FAILED",
						  "errorMessage": "Unable to authenticate user with Apple Sign-In",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "409",
			description = "User already registered",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ResponseDto.class),
				examples = @ExampleObject(
					name = "User already exists",
					value = """
						{
						  "statusMsg": "Conflict occurred. User already registered.",
						  "statusCode": "409"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "429",
			description = "Rate limit exceeded",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(type = "object"),
				examples = @ExampleObject(
					name = "Rate limit exceeded",
					value = """
						{
						  "error": "Rate limit exceeded"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "500",
			description = "Internal server error",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Internal server error",
				 value = """
						{
						  "apiPath": "uri=/api/auth/apple",
						  "httpStatus": 500,
						  "errorCode": "INTERNAL_ERROR",
						  "errorMessage": "An error occurred. Please try again or contact Dev team",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		)
	})
	@PostMapping("/apple")
	ResponseEntity<?> oauthAppleRegister(@Valid @RequestBody AppleLoginRequest request) {
		return appleAuthService.handleOauthMethod(request);
	}

	@Operation(
		summary = "Apple OAuth Callback",
		description = "Callback endpoint for Apple OAuth flow (placeholder implementation)",
		tags = {"Authentication"},
		parameters = {
			@Parameter(ref = "#/components/parameters/Accept-Language")
		}
	)
	@ApiResponses(value = {
		@ApiResponse(
			responseCode = "200",
			description = "Callback processed successfully"
		)
	})
	@PostMapping("/callback")
	public ResponseEntity<?> callback(){
		return ResponseEntity.ok().build();
	}

	@Operation(
		summary = "Complete User Onboarding",
		description = "Completes the onboarding process for authenticated users with ONBOARDING role by updating their profile information",
		tags = {"Authentication"},
		security = @SecurityRequirement(name = "bearerAuth"),
		parameters = {
			@Parameter(ref = "#/components/parameters/Accept-Language")
		}
	)
	@ApiResponses(value = {
		@ApiResponse(
			responseCode = "200",
			description = "Onboarding completed successfully",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ResponseDto.class),
				examples = @ExampleObject(
					name = "Successful onboarding",
					value = """
						{
						  "statusMsg": "Request processed successfully",
						  "statusCode": "200"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "304",
			description = "Onboarding update failed - not modified",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ResponseDto.class),
				examples = @ExampleObject(
					name = "Update failed",
					value = """
						{
						  "statusMsg": "Data modification failed.",
						  "statusCode": "304"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "400",
			description = "Validation errors in onboarding request",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Validation error",
					value = """
						{
						  "apiPath": "uri=/api/auth/onboard",
						  "httpStatus": 400,
						  "errorCode": "VALIDATION_ERROR",
						  "errorMessage": "Validation failed for request parameters",
						  "errorTime": "2025-10-02T14:30:45.123",
						  "fieldErrors": [
						    {
						      "field": "username",
						      "rejectedValue": "user@123",
						      "message": "username must contain only alphanumeric characters"
						    },
						    {
						      "field": "dateOfBirth",
						      "rejectedValue": "2010-01-01",
						      "message": "User must be at least 13 years old"
						    }
						  ]
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "401",
			description = "Authentication token missing or invalid",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Invalid token",
					value = """
						{
						  "apiPath": "uri=/api/auth/onboard",
						  "httpStatus": 401,
						  "errorCode": "INVALID_TOKEN",
						  "errorMessage": "JWT token is invalid or expired",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "403",
			description = "Access denied - user does not have ONBOARDING role",
		 content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Access denied",
					value = """
						{
						  "apiPath": "uri=/api/auth/onboard",
						  "httpStatus": 403,
						  "errorCode": "ACCESS_DENIED",
						  "errorMessage": "User does not have required ONBOARDING role",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "500",
			description = "Internal server error",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Internal server error",
					value = """
						{
						  "apiPath": "uri=/api/auth/onboard",
						  "httpStatus": 500,
						  "errorCode": "INTERNAL_ERROR",
						  "errorMessage": "An error occurred. Please try again or contact Dev team",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		)
	})
	@PatchMapping("/onboard")
	@PreAuthorize("hasRole('ONBOARDING')")
	ResponseEntity<ResponseDto> onboardRegister(@Valid @RequestBody OnboardRequest onboardRequest,
	                                            @Parameter(hidden = true) Authentication authentication) {

		String providerId = ((Jwt) authentication.getPrincipal()).getSubject();
		boolean check = userService.processOnboardingUpdate(onboardRequest, providerId);
		if (check) {
			log.info("authenticated user onboard complete: {}", authentication.getName());
			return ResponseEntity.status(HttpStatus.OK).body(new ResponseDto(
					ResponseConstants.MESSAGE_200, ResponseConstants.STATUS_200
			));
		} else {
			log.error("authenticated user onboard failed: {}", authentication.getName());
			return ResponseEntity.status(HttpStatus.NOT_MODIFIED).body(new ResponseDto(
					ResponseConstants.MESSAGE_304, ResponseConstants.STATUS_304));
		}
	}

	@Operation(
		summary = "Refresh Access Token",
		description = "Generates a new access token and refresh token pair using a valid refresh token",
		tags = {"Authentication"},
		parameters = {
			@Parameter(ref = "#/components/parameters/X-Tripapp-Version"),
			@Parameter(ref = "#/components/parameters/X-Tripapp-Nonce"),
			@Parameter(ref = "#/components/parameters/Accept-Language")
		}
	)
	@ApiResponses(value = {
		@ApiResponse(
			responseCode = "200",
			description = "Token refresh successful",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ResponseAccessRefreshDto.class),
				examples = @ExampleObject(
					name = "Successful token refresh",
					value = """
						{
						  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
						  "refreshToken": "newtoken1234567890abcdef1234567890abc"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "400",
			description = "Invalid refresh token format or validation errors",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = {
					@ExampleObject(
						name = "Invalid refresh token format",
						value = """
							{
							  "apiPath": "uri=/api/auth/refresh",
							  "httpStatus": 400,
							  "errorCode": "VALIDATION_ERROR",
							  "errorMessage": "Validation failed for request parameters",
							  "errorTime": "2025-10-02T14:30:45.123",
							  "fieldErrors": [
							    {
							      "field": "refreshToken",
							      "rejectedValue": "invalid_token_format",
							      "message": "Invalid refresh token format"
							    }
							  ]
							}
							"""
					),
					@ExampleObject(
						name = "Invalid provider ID format",
						value = """
							{
							  "apiPath": "uri=/api/auth/refresh",
							  "httpStatus": 400,
							  "errorCode": "VALIDATION_ERROR",
							  "errorMessage": "Validation failed for request parameters",
							  "errorTime": "2025-10-02T14:30:45.123",
							  "fieldErrors": [
							    {
							      "field": "providerId",
							      "rejectedValue": "invalid_provider",
							      "message": "Invalid providerId format: Google sub (21 digits), Apple sub (2–3 dot-separated)"
							    }
							  ]
							}
							"""
					)
				}
			)
		),
		@ApiResponse(
			responseCode = "401",
			description = "Refresh token expired, invalid, or doesn't match provider ID",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = {
					@ExampleObject(
						name = "Expired refresh token",
						value = """
							{
							  "apiPath": "uri=/api/auth/refresh",
							  "httpStatus": 401,
							  "errorCode": "TOKEN_EXPIRED",
							  "errorMessage": "Refresh token has expired",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					),
					@ExampleObject(
						name = "Invalid refresh token",
						value = """
							{
							  "apiPath": "uri=/api/auth/refresh",
							  "httpStatus": 401,
							  "errorCode": "INVALID_TOKEN",
							  "errorMessage": "Refresh token is invalid or does not exist",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					),
					@ExampleObject(
						name = "Token-Provider mismatch",
						value = """
							{
							  "apiPath": "uri=/api/auth/refresh",
							  "httpStatus": 401,
							  "errorCode": "TOKEN_MISMATCH",
							  "errorMessage": "Refresh token does not belong to the specified provider ID",
							  "errorTime": "2025-10-02T14:30:45.123"
							}
							"""
					)
				}
			)
		),
		@ApiResponse(
			responseCode = "404",
			description = "User not found for the given provider ID",
		 content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "User not found",
					value = """
						{
						  "apiPath": "uri=/api/auth/refresh",
						  "httpStatus": 404,
						  "errorCode": "USER_NOT_FOUND",
						  "errorMessage": "User not found for the provided provider ID",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		),
		@ApiResponse(
			responseCode = "500",
			description = "Internal server error",
			content = @Content(
				mediaType = MediaType.APPLICATION_JSON_VALUE,
				schema = @Schema(implementation = ErrorResponseDto.class),
				examples = @ExampleObject(
					name = "Internal server error",
					value = """
						{
						  "apiPath": "uri=/api/auth/refresh",
						  "httpStatus": 500,
						  "errorCode": "INTERNAL_ERROR",
						  "errorMessage": "An error occurred. Please try again or contact Dev team",
						  "errorTime": "2025-10-02T14:30:45.123"
						}
						"""
				)
			)
		)
	})
	@PostMapping("/refresh")
	public ResponseEntity<?> postRefreshToken(@Valid @RequestBody RequestRefreshTokenDto requestRefreshTokenDto) {
		RefreshTokenDto validatedToken = tokenService.validateRefreshToken(
				requestRefreshTokenDto.refreshToken(), requestRefreshTokenDto.providerId());
		String refreshToken = tokenService.replaceRefreshToken(validatedToken);

		UsersDto savedUserDto = userService.fetchUserByProviderId(validatedToken.getProviderId());
		String accessToken = tokenService.generateAccessToken(savedUserDto);

		return ResponseEntity.ok(new ResponseAccessRefreshDto(
				accessToken, refreshToken
		));
	}


}
