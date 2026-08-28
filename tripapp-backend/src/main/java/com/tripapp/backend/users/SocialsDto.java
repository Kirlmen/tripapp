package com.tripapp.backend.users;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Pattern;

/**
 * DTO for managing user's social media handles.
 * Contains usernames for various social media platforms.
 *
 * @param instagramUsername Instagram username (1-30 characters, alphanumeric with periods and underscores)
 * @param tiktokUsername TikTok username (1-24 characters, alphanumeric with periods and underscores)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
		description = "Social media handles associated with the user's profile. " +
				"All fields are optional and can be null if not set.",
		example = """
				{
				  "instagramUsername": "johndoe_traveler",
				  "tiktokUsername": "johndoe"
				}
				"""
)
public record SocialsDto(
		@Nullable
		@Pattern(regexp = "^[a-zA-Z0-9_.]{1,30}$(?<![.])$", message = "{validation.username.format}")
		@Schema(
				description = "Instagram username. Must be 1-30 characters long and can only contain letters, numbers, periods, and underscores. Cannot end with a period.",
				example = "johndoe_traveler",
				nullable = true,
				maxLength = 30,
				pattern = "^[a-zA-Z0-9_.]{1,30}$(?<![.])$"
		)
		String instagramUsername,

		@Nullable
		@Pattern(regexp = "^[a-zA-Z0-9_.]{1,24}$(?<![.])$", message = "{validation.username.format}")
		@Schema(
				description = "TikTok username. Must be 1-24 characters long and can only contain letters, numbers, periods, and underscores. Cannot end with a period.",
				example = "johndoe",
				nullable = true,
				maxLength = 24,
				pattern = "^[a-zA-Z0-9_.]{1,24}$(?<![.])$"
		)
		String tiktokUsername
) {
}
