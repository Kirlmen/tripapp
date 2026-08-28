package com.tripapp.backend.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


@Schema(
    name = "GoogleLoginRequest",
    description = "Request payload for Google OAuth2 authentication with PKCE"
)
public record GoogleLoginRequest(
                                @Schema(
                                    description = "Google OAuth2 authorization code obtained from the authorization server",
                                    example = "4/0AcvDMrAA...",
                                    pattern = "^4/0.*",
                                    minLength = 30
                                )
                                @NotBlank(message = "authcode cannot be blank or null.")
                                @Pattern(regexp = "^4/0.*", message = "invalid authcode pattern.")
                                @Size(min = 30)
                                String authorizationCode,

                                @Schema(
                                    description = "OAuth provider identifier",
                                    example = "google",
                                    allowableValues = {"google", "apple"}
                                )
                                @NotBlank(message = "provider field cannot be blank or null.")
                                @Pattern(regexp = "^(google|apple)$", message = "accepts only 'google' or 'apple' options.")
                                String provider,

                                @Schema(
                                    description = "PKCE code verifier used in the authorization flow",
                                    example = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk",
                                    minLength = 43,
                                    maxLength = 128
                                )
                                @NotBlank(message = "codeVerifier cannot be blank or null.")
                                @Size(min = 43, max = 128, message = "codeVerifier length error.")
                                String codeVerifier,

                                @Schema(
                                    description = "Optional state parameter for additional security",
                                    example = "random_state_string_123",
                                    maxLength = 255,
                                    pattern = "^[a-zA-Z0-9._~-]*$"
                                )
                                @Size(max = 255, message = "state must be at most 255 characters.")
                                @Pattern(regexp = "^[a-zA-Z0-9._~-]*$", message = "state contains invalid characters.")
                                String state
                                 ) {}
