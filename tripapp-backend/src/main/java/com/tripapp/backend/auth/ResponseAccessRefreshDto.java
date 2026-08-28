package com.tripapp.backend.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "ResponseAccessRefreshDto",
    description = "Response containing access token and refresh token pair"
)
public record ResponseAccessRefreshDto(
    @Schema(
        description = "JWT access token for API authentication",
        example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0dXNyXzEyMzQ1Njc4OTAiLCJpYXQiOjE2MzQ1Njc4OTAsImV4cCI6MTYzNDU3MTQ5MH0.abc123def456ghi789...",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    String accessToken,

    @Schema(
        description = "Refresh token for obtaining new access tokens",
        example = "abcdef1234567890abcdef1234567890abcdef123",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    String refreshToken) {
}
