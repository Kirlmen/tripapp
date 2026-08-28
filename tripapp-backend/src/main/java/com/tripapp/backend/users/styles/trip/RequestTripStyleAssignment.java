package com.tripapp.backend.users.styles.trip;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * DTO for creating or deleting a single trip style assignment.
 * Represents the association between one trip and one trip style.
 *
 * @param tripId the ID of the trip
 * @param tripStyleId the ID of the trip style
 */
@Schema(
		description = "Request body for creating or deleting a single trip style assignment. " +
				"Represents a one-to-one association between a trip and a trip style. " +
				"Used in POST requests to add a style to a trip, or DELETE requests to remove a style from a trip.",
		example = """
				{
				  "tripId": 1,
				  "tripStyleId": 3
				}
				"""
)
public record RequestTripStyleAssignment(
		@Schema(
				description = "The unique identifier of the trip. Must be a valid trip ID belonging to the authenticated user.",
				example = "1"
		)
		@NotNull
		Integer tripId,

		@Schema(
				description = "The unique identifier of the trip style to assign or remove. Must correspond to a valid trip style from the trip_styles table.",
				example = "3"
		)
		@NotNull
		Integer tripStyleId
) {
}



