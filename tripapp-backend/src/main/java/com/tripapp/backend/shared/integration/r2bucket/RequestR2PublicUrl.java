package com.tripapp.backend.shared.integration.r2bucket;

import io.swagger.v3.oas.annotations.media.Schema;
import org.hibernate.validator.constraints.URL;

/**
 * DTO for confirming uploaded avatar with its public URL.
 * Used to save the public URL of successfully uploaded user avatars.
 *
 * @author Volkan Bayrak
 */
@Schema(
		description = "Request body for confirming avatar upload with the public URL from R2 bucket",
		example = """
				{
				  "publicUrl": "https://cdn.tripapp.com/avatars/user123/profile.jpg"
				}
				"""
)
public record RequestR2PublicUrl(
		@Schema(
				description = "The public URL of the uploaded avatar image from R2/CDN. Must be a valid HTTPS URL.",
				example = "https://cdn.tripapp.com/avatars/user123/profile.jpg",
				format = "uri",
				requiredMode = Schema.RequiredMode.REQUIRED,
				pattern = "^https?://.+",
				maxLength = 2048
		)
		@URL
		String publicUrl
) {
}
