package com.tripapp.backend.home;

import com.tripapp.backend.matching.UserMatchingDto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;

import java.time.LocalDate;

/**
 * DTO representing a user matching result for trip recommendations.
 * Contains user profile information along with match quality metrics.
 */
@Schema(
		description = "User matching result with profile and compatibility score",
		example = """
				{
				  "user": {
				    "providerId": "000708.d56ecba95b1445cf83ec40bfb2865e51.2227",
				    "name": "Cuma H.",
				    "username": "lglglfkkf",
				    "travelerStyles": ["Adventure", "Budget"],
				    "knownLanguages": ["English", "Turkish"]
				  },
				  "daysMatch": 5,
				  "score": 0.85
				}
				"""
)
public record home_MatchingResult(
		@Schema(description = "User profile with travel preferences")
		UserMatchingDto user,

		@Schema(
				description = "Start date of the matching user's trip",
				example = "2025-12-01",
				format = "date"
		)
		LocalDate startDate,

		@Schema(
				description = "End date of the matching user's trip",
				example = "2025-12-10",
				format = "date"
		)
		LocalDate endDate,

		@Schema(
				description = "Number of overlapping travel days between users' trips",
				example = "5",
				nullable = true
		)
		@Nullable
		Long daysMatch,

		@Schema(
				description = "Compatibility score between 0.0 and 1.0",
				example = "0.85",
				minimum = "0.0",
				maximum = "1.0"
		)
		double score
) {
}
