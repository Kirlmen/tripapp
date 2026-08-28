package com.tripapp.backend.matching;

import com.tripapp.backend.users.SocialsDto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * DTO for user matching results.
 * Contains user profile data including travel preferences and languages.
 * Used when displaying matched users for trips.
 *
 * @author Volkan Bayrak
 */
@Schema(
		description = "User profile information with travel preferences for matching results",
		example = """
				{
				  "providerId": "000708.d56ecba95b1445cf83ec40bfb2865e51.2227",
				  "name": "Cuma H.",
				  "username": "lglglfkkf",
				  "country": "PL",
				  "gender": "Male",
				  "avatarUrl": "https://example.com/avatar.jpg",
				  "travelerStyles": ["Adventure", "Budget", "Cultural"],
				  "knownLanguages": ["English", "Turkish", "Polish"]
				}
				"""
)
public record UserMatchingDto(
		@Schema(
				description = "User's unique provider ID",
				example = "000708.d56ecba95b1445cf83ec40bfb2865e51.2227"
		)
		String providerId,

		@Schema(
				description = "User's display name",
				example = "Cuma H."
		)
		String name,

		@Schema(
				description = "User's username",
				example = "lglglfkkf"
		)
		String username,

		@Schema(
				description = "ISO 3166-1 alpha-2 country code",
				example = "PL"
		)
		String country,

		@Schema(
				description = "User's gender",
				example = "Male"
		)
		String gender,

		@Schema(
				description = "URL to user's avatar image",
				example = "https://example.com/avatar.jpg"
		)
		String avatarUrl,

		@Schema(
				description = "List of traveler style names that describe how this user likes to travel",
				example = "[\"Adventure\", \"Budget\", \"Cultural\"]"
		)
		List<String> travelerStyles,

		@Schema(
				description = "List of languages the user knows or speaks",
				example = "[\"English\", \"Turkish\", \"Polish\"]"
		)
		List<String> knownLanguages,
		SocialsDto socialsDto
) {
}

