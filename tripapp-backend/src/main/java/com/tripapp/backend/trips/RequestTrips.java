package com.tripapp.backend.trips;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO for trip queries and responses.
 * Contains essential trip information without sensitive data.
 *
 * @param countryCode ISO 3-letter country code
 * @param city city name
 * @param startDate trip start date
 * @param endDate trip end date
 * @param status current trip status
 */
@Schema(
		description = "Trip information containing destination details, travel dates, and current status. " +
				"Used for both request and response payloads in trip management operations.",
		example = """
				{
					"countryCode": "US",
					"city": "New York",
					"startDate": "2026-03-15",
					"endDate": "2026-03-22",
					"status": "PLANNED"
				}
				"""
)
public record RequestTrips(
		@Schema(
				description = "ISO 3166-1 alpha-2 country code representing the destination country. Must be exactly 2 uppercase letters.",
				example = "US",
				minLength = 2,
				maxLength = 2,
				pattern = "^[A-Z]{2}$"
		)
		@NotNull
		@Size(min = 2, max = 2)
		@Pattern(regexp = "^[A-Z]{2}$")
		String countryCode,

		@Schema(
				description = "Name of the destination city within the country. Required for trip planning and matching with other travelers.",
				example = "New York",
				maxLength = 255
		)
		@NotNull
		@Size(max = 255)
		String city,

		@Schema(
				description = "Start date of the trip in ISO-8601 format (YYYY-MM-DD). Must be before or equal to the end date. " +
						"Dates are stored without timezone information - use your local date.",
				example = "2026-03-15",
				type = "string",
				format = "date"
		)
		@NotNull
		LocalDate startDate,

		@Schema(
				description = "End date of the trip in ISO-8601 format (YYYY-MM-DD). Must be after or equal to the start date. " +
						"Dates are stored without timezone information - use your local date.",
				example = "2026-03-22",
				type = "string",
				format = "date"
		)
		@NotNull
		LocalDate endDate,

		@Schema(
				description = "Current status of the trip indicating its lifecycle stage. " +
						"PLANNED: Trip is scheduled but not started yet. " +
						"ACTIVE: Trip is currently in progress. " +
						"COMPLETED: Trip has finished. " +
						"CANCELLED: Trip was cancelled and won't take place.",
				example = "PLANNED",
				implementation = TripsStatus.class,
				allowableValues = {"PLANNED", "ACTIVE", "COMPLETED", "CANCELLED"}
		)
		@NotNull
		TripsStatus status,

		@Schema(
				description = "List of trip style IDs associated with this trip. Users can select up to 3 styles. " +
						"These styles help match travelers with similar interests.",
				example = "[1, 3, 5]",
				maxLength = 3
		)
		@Nullable
		@Size(max = 3, message = "Maximum 3 trip styles allowed")
		List<Integer> tripStyleIds
) {
}
