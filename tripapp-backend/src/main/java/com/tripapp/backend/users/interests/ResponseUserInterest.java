package com.tripapp.backend.users.interests;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO for user interest response.
 * Represents the association between a user and their selected interests.
 *
 * @param userProviderId unique identifier for the user from the OAuth provider (not serialized to JSON)
 * @param interestId the ID of the assigned interest
 */
@Schema(
		description = "Response representing a user's interest assignment.",
		example = """
				{
				  "interestId": "1"
				}
				"""
)
public record ResponseUserInterest(
		@JsonIgnore  // Not needed in response since we already have the userdto
		@Schema(hidden = true)  // Hide from OpenAPI docs
		String userProviderId,

		@Schema(
				description = "The ID of the interest assigned to this user. " +
						"Corresponds to an interest from the interests table.",
				example = "1"
		)
		String interestId
) {
}

