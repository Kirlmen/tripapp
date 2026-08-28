package com.tripapp.backend.users.styles.traveler;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * DTO for managing user traveler style assignments.
 * Contains a list of traveler style IDs to be assigned to, removed from, or replaced in the user's profile.
 *
 * @param travelStyleId list of traveler style IDs
 */
@Schema(
		description = "Request body for managing user traveler styles. " +
				"Contains a list of traveler style IDs that represent the user's travel preferences and personality.",
		example = """
				{
				  "travelStyleId": [1, 3, 5]
				}
				"""
)
public record RequestUserTravelStyle(
		@Schema(
				description = "List of traveler style IDs. Each ID must correspond to a valid traveler style from the traveler_styles table. " +
						"The behavior depends on the HTTP method: " +
						"POST adds these styles, DELETE removes them, PUT replaces all existing styles with these.",
				example = "[1, 3, 5]",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotNull
		List<Integer> travelStyleId
) {
}
