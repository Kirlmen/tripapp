package com.tripapp.backend.users.styles.trip;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * DTO for replacing trip style assignments for a specific trip.
 * All existing trip styles for the trip will be replaced with the provided list.
 *
 * @param tripId the ID of the trip whose styles should be replaced
 * @param tripStyleId list of trip style IDs to assign to the trip
 */
@Schema(
		description = "Request body for replacing all trip style assignments for a specific trip. " +
				"This operation removes all existing trip styles for the trip and replaces them with the provided list. " +
				"Use this when you want to completely update the trip's styles rather than adding individual styles.",
		example = """
				{
				  "tripId": 1,
				  "tripStyleId": [1, 3, 5]
				}
				"""
)
public record RequestReplaceTripStyle(
		@Schema(
				description = "The unique identifier of the trip whose styles should be replaced. Must be a valid trip ID belonging to the authenticated user.",
				example = "1"
		)
		@NotNull
		Integer tripId,

		@Schema(
				description = "List of trip style IDs to assign to this trip. All existing styles will be removed and replaced with this list. " +
						"Maximum 3 styles recommended per trip. Each ID must correspond to a valid trip style from the trip_styles table.",
				example = "[1, 3, 5]"
		)
		@NotNull
		List<Integer> tripStyleId
) {
}



