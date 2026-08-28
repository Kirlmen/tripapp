package com.tripapp.backend.auth;

import com.tripapp.backend.auth.security.ProviderID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(
    name = "RequestRefreshTokenDto",
    description = "Request payload for refreshing access tokens"
)
public record RequestRefreshTokenDto(

		@Schema(
		    description = "Refresh token in the format 'trt_' followed by 43 characters",
		    example = "trt_abcdef1234567890abcdef1234567890abcdef123",
		    pattern = "^trt_[A-Za-z0-9_-]{43}$",
		    requiredMode = Schema.RequiredMode.REQUIRED
		)
		@Pattern(regexp = "^trt_[A-Za-z0-9_-]{43}$", message = "Invalid refresh token format")
		@NotBlank(message = "refreshToken cannot be blank or null.")
		String refreshToken,


		@Schema(
		    description = "Provider-specific user identifier (Google: 21 digits, Apple: 2-3 dot-separated segments)",
		    example = "tusr_123456789012345678901",
		    pattern = "^tusr_(?:[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+){0,2}|[0-9]{21}|[A-Za-z0-9]+(?:\\.[A-Za-z0-9]+){1,2})$",
		    requiredMode = Schema.RequiredMode.REQUIRED
		)
		@ProviderID
		@NotBlank(message = "providerId cannot be blank or null.")
		String providerId) {
}
