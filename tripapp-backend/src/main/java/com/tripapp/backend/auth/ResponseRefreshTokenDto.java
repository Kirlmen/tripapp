package com.tripapp.backend.auth;

public record ResponseRefreshTokenDto(
		String statusMsg,
		String statusCode,
		String refreshToken) {
}
