package com.tripapp.backend.users;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * DTO for editing user profile details.
 * Only the provided (non-null) fields will be updated.
 * Fields set to null will not be changed.
 *
 * @author Volkan Bayrak
 */
@Schema(
		description = "Request body for updating user profile details. Only provided fields will be updated (partial update).",
		example = """
				{
				  "name": "John Doe",
				  "dateOfBirth": "1995-06-15",
				  "country": "US"
				}
				"""
)
//todo: username change with cooldown?
public record EditUserDetailsDto(
		@Schema(
				description = "User's full name. If null, the name will not be updated.",
				example = "John Doe",
				nullable = true,
				maxLength = 255
		)
		String name,

		@Schema(
				description = "User's date of birth in YYYY-MM-DD format. User must be at least 18 years old. If null, the date of birth will not be updated.",
				example = "1995-06-15",
				nullable = true,
				format = "date"
		)
		LocalDate dateOfBirth,

		@Schema(
				description = "ISO 3166-1 alpha-2 country code (e.g., US, GB, DE). If null, the country will not be updated.",
				example = "US",
				nullable = true,
				minLength = 2,
				maxLength = 2
		)
		String country,
		SocialsDto socialsDto,
		String aboutMe
) {
}
