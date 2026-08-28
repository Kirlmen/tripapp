package com.tripapp.backend.users.styles.trip;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO for trip style information in API responses.
 * Contains essential trip style details without the full entity overhead.
 *
 * @param id unique trip style identifier
 * @param name internal system name
 * @param displayName human-readable display name
 */
@Schema(
		description = "Trip style information returned in API responses. " +
				"Contains the essential details of a trip style without full entity metadata. " +
				"Used when returning trip style information as part of trip responses.",
		example = """
				{
				  "id": 1,
				  "name": "BACKPACKING_STYLE",
				  "displayName": "Backpacking Style"
				}
				"""
)
public record ResponseTripStyle(
		@Schema(
				description = "Unique identifier for the trip style.",
				example = "1"
		)
		Integer id,

		@Schema(
				description = "Internal system name for the trip style. Typically uppercase with underscores.",
				example = "BACKPACKING_STYLE"
		)
		String name,

		@Schema(
				description = "Human-readable display name shown to users in the UI.",
				example = "Backpacking Style"
		)
		String displayName
) {
}
