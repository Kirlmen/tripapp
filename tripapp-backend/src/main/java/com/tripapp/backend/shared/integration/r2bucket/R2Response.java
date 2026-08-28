package com.tripapp.backend.shared.integration.r2bucket;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Response containing the user's avatar URL")
public record R2Response(
		@Schema(description = "Public URL of the user's avatar image", example = "https://pub-example.r2.dev/avatars/user123.jpg")
		String avatarUrl
) {
}
