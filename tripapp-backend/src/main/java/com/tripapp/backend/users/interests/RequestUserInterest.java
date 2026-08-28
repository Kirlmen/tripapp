package com.tripapp.backend.users.interests;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * DTO for managing user interest assignments.
 * Contains a list of interest IDs to be assigned to, removed from, or replaced in the user's profile.
 *
 * @param interestIds list of interest IDs
 */
@Schema(
		description = "Request body for managing user interests. " +
				"Contains a list of interest IDs that represent the user's hobbies, activities, and passions.",
		example = """
				{
				  "interestIds": [1, 3, 5]
				}
				"""
)
public record RequestUserInterest(
		@Schema(
				description = "List of interest IDs. Each ID must correspond to a valid interest from the interests table. " +
						"The behavior depends on the HTTP method: " +
						"POST adds these interests, DELETE removes them, PUT replaces all existing interests with these.",
				example = "[1, 3, 5]",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		@NotNull
		List<Integer> interestIds
) {
}

