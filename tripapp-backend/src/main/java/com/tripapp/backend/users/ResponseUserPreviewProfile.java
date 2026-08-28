package com.tripapp.backend.users;

public record ResponseUserPreviewProfile(
		String providerId,
		String name,
		String username,
		String avatarUrl
) {
}
