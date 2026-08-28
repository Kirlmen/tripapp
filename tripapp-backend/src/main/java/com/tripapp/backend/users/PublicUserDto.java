package com.tripapp.backend.users;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tripapp.backend.users.interests.InterestDto;
import com.tripapp.backend.users.styles.traveler.TravelerStyleDto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.Set;

/**
 * DTO for user's publicly exposed profile information.
 * Contains user data that can be safely exposed to the frontend.
 * Includes email address (for authenticated user viewing their own profile).
 *
 * @author Volkan Bayrak
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
		description = "Public user profile information returned by the API (includes email for own profile)",
		example = """
				{
				  "email": "user@example.com",
				  "name": "John Doe",
				  "username": "johndoe123",
				  "country": "US",
				  "gender": "MALE",
				  "dateOfBirth": "1995-06-15",
				  "aboutMe": "Love to travel and explore new places"
				}
				"""
)
public record PublicUserDto(
		@Schema(
				description = "User's email address (only visible to the user themselves)",
				example = "user@example.com",
				format = "email"
		)
		String email,

		@Schema(
				description = "User's full name",
				example = "John Doe",
				maxLength = 255
		)
		String name,

		@Schema(
				description = "Unique username",
				example = "johndoe123",
				maxLength = 50
		)
		String username,

		@Schema(
				description = "ISO 3166-1 alpha-2 country code",
				example = "US",
				minLength = 2,
				maxLength = 2
		)
		String country,

		@Schema(
				description = "User's gender",
				example = "MALE",
				allowableValues = {"MALE", "FEMALE"}
		)
		String gender,

		@Schema(
				description = "User's date of birth in YYYY-MM-DD format",
				example = "1995-06-15",
				format = "date"
		)
		LocalDate dateOfBirth,

		@Schema(
				description = "User's social media handles"
		)
		SocialsDto socialsDto,

		@Schema(
				description = "User's about me / bio text",
				example = "Love to travel and explore new places",
				maxLength = 160
		)
		String aboutMe,

		@Schema(
				description = "User's preferred traveler styles"
		)
		Set<TravelerStyleDto> travelerStyles,

		@Schema(
				description = "Languages that the user knows or speaks"
		)
		Set<UserKnownLanguageDto> knownLanguages,

		@Schema(
				description = "User's interests and hobbies"
		)
		Set<InterestDto> interests

		// NOTE: Trips and visited countries are NOT included here.
		// They are provided separately in the ResponseProfile/ResponsePublicProfile// with more detailed information (e.g., trips include trip styles).
) {}

