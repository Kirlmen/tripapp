package com.tripapp.backend.trips;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Request DTO for creating multiple trips.
 *
 * @param tripsList list of trips to create
 */
@Schema(
		description = "Request payload for creating one or more trips in a single operation. " +
				"Allows batch creation of trips for better performance when planning multiple travel destinations. " +
				"Each trip in the list must contain valid country code, city, dates, and status.",
		example = """
				{
				  "tripsList": [
				    {
				     "countryCode": "US",
				      "city": "New York",
				      "startDate": "2026-03-15",
				      "endDate": "2026-03-22",
				      "status": "PLANNED",
				      "tripStyleIds": [
				        1,3,5
				      ]
				    },
				     {
				     "countryCode": "US",
				      "city": "New Jersey",
				      "startDate": "2026-05-15",
				      "endDate": "2026-05-22",
				      "status": "PLANNED",
				      "tripStyleIds": [
				        1,2
				      ]
				    }
				  ]
				}
				"""
)
public record RequestTripsList(
		@ArraySchema(
				schema = @Schema(implementation = RequestTrips.class),
				minItems = 1,
				arraySchema = @Schema(
						description = "List of trips to create. Must contain at least one trip. " +
								"Each trip will be validated for overlapping dates with the same destination. " +
								"Provider ID will be automatically assigned from the authentication token."
				)
		)
		@NotNull
		List<RequestTrips> tripsList
) {
}
