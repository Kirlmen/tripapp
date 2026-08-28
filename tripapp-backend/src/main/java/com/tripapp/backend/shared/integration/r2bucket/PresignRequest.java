package com.tripapp.backend.shared.integration.r2bucket;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to generate a presigned URL for avatar upload")
public record PresignRequest(
		@Schema(description = "Original filename with extension (e.g., 'profile.jpg')", example = "avatar.jpg")
		@NotBlank(message = "Filename cannot be blank")
		@Size(max = 255, message = "Filename must not exceed 255 characters")
		@Pattern(
				regexp = "^[a-zA-Z0-9_\\-. ]+\\.(jpg|jpeg|png|webp)$",
				message = "Filename must contain only alphanumeric characters, spaces, dots, hyphens, underscores and end with .jpg, .jpeg, .png, or .webp"
		)
		String filename
) {
}
