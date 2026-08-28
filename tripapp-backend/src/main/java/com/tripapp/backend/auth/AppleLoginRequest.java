package com.tripapp.backend.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(
    name = "AppleLoginRequest",
    description = "Request payload for Apple Sign-In authentication"
)
public record AppleLoginRequest(
                                @Schema(
                                    description = "Apple Sign-In authorization code obtained from the authorization server",
                                    example = "c1a2b3c4d5e6f7g8h9i0...",
                                    minLength = 30
                                )
                                @NotBlank(message = "authcode cannot be blank or null.")
                                @Size(min = 30)
                                String authorizationCode,

                                @Schema(
                                    description = "OAuth provider identifier",
                                    example = "apple",
                                    allowableValues = {"google", "apple"}
                                )
                                @NotBlank(message = "provider field cannot be blank or null.")
                                @Pattern(regexp = "^(google|apple)$", message = "accepts only 'google' or 'apple' options.")
                                String provider,

                                @Schema(
                                    description = "Cryptographic nonce used to prevent replay attacks",
                                    example = "abc123def456ghi789jkl012mno345pqr678",
                                    minLength = 32,
                                    maxLength = 64,
                                    pattern = "^[0-9A-Za-z._-]+$"
                                )
                                @NotBlank(message = "nonce cannot be blank or null.")
                                @Size(min = 32, max = 64, message = "nonce must be between 32 and 64 characters.")
                                @Pattern(regexp = "^[0-9A-Za-z._-]+$", message = "nonce contains invalid characters.")
                                String nonce,

                                @Schema(
                                    description = "State parameter for maintaining state between authorization request and callback",
                                    example = "secure_random_state_abc123",
                                    minLength = 16,
                                    maxLength = 255,
                                    pattern = "^[a-zA-Z0-9._~-]+$"
                                )
                                @NotBlank(message = "State cannot be blank or null.")
                                @Size(min = 16, max = 255, message = "State must be between 16 and 255 characters.")
                                @Pattern(regexp = "^[a-zA-Z0-9._~-]+$", message = "State contains invalid characters.")
                                String state,

                                @Schema(
                                    description = "Optional user information provided by Apple at the first sign-in",
                                    nullable = true
                                )
                                @Nullable
                                @Valid
                                RequestUserInfo requestUserInfo) {}
