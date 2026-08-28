package com.tripapp.backend.home;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;

import java.time.LocalDate;

/**
 * Request DTO for finding matching users in a specific city.
 * Used to search for compatible travelers in a destination.
 *
 * @param cityName the name of the city to search for matches
 * @param countryCode ISO 3166-1 alpha-2 country code of the city
 */
@Schema(
		description = "Request body to find matching travelers for a specific city",
		example = """
				{
				  "cityName": "Berlin",
				  "countryCode": "DE"
				}
				"""
)
public record home_RequestCityUserMatch(
		@Schema(
				description = "Name of the city to find matching travelers",
				example = "Berlin",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		String cityName,

		@Schema(
				description = "ISO 3166-1 alpha-2 country code",
				example = "DE",
				minLength = 2,
				maxLength = 2,
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		String countryCode,

		@Schema(
				description = "Optional start date filter for matching trips",
				example = "2025-12-01",
				format = "date",
				nullable = true
		)
		@Nullable
		LocalDate startDate,

		@Schema(
				description = "Optional end date filter for matching trips",
				example = "2025-12-10",
				format = "date",
				nullable = true
		)
		@Nullable
		LocalDate endDate
) {
}
