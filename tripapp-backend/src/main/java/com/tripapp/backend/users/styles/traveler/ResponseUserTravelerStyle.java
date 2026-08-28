package com.tripapp.backend.users.styles.traveler;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO for user traveler style response.
 * Represents the association between a user and their selected traveler styles.
 *
 * @param userProviderId unique identifier for the user from the OAuth provider (not serialized to JSON)
 * @param styleId the ID of the assigned traveler style
 */
@Schema(
		description = "Response representing a user's traveler style assignment.",
		example = """
				{
				  "styleId": "1"
				}
				"""
)
public record ResponseUserTravelerStyle(
		@JsonIgnore  // Not needed in response since we already have the userdto
		@Schema(hidden = true)  // Hide from OpenAPI docs
		String userProviderId,

		@Schema(
				description = "The ID of the traveler style assigned to this user. " +
						"Corresponds to a traveler style from the traveler_styles table.",
				example = "1"
		)
		String styleId
) {
}

