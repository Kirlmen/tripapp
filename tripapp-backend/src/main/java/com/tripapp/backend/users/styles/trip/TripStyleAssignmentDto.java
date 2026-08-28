package com.tripapp.backend.users.styles.trip;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO for trip style assignment information.
 * Represents the association between a trip and a trip style.
 *
 * @author Volkan Bayrak
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
		description = "Represents a trip style assignment linking a trip with a specific trip style. " +
				"This is used to categorize trips and help with matching users with compatible travel experiences.",
		example = """
				{
				  "tripId": 1,
				  "tripStyleId": 2,
				  "tripStyleName": "MUSEUM_CRAWLER",
				  "tripStyleDisplayName": "Museum Crawler"
				}
				"""
)
public record TripStyleAssignmentDto(
		@Schema(
				description = "ID of the trip this style is assigned to",
				example = "1"
		)
		Integer tripId,

		@Schema(
				description = "ID of the trip style being assigned",
				example = "2"
		)
		Integer tripStyleId,

		@Schema(
				description = "Internal system name of the trip style",
				example = "MUSEUM_CRAWLER"
		)
		String tripStyleName,

		@Schema(
				description = "Human-readable display name of the trip style",
				example = "Museum Crawler"
		)
		String tripStyleDisplayName
) {
	/**
	 * Converts a TripStyleAssignments entity to a DTO.
	 *
	 * @param entity the TripStyleAssignments entity to convert
	 * @return TripStyleAssignmentDto or null if entity is null
	 */
	public static TripStyleAssignmentDto fromEntity(TripStyleAssignments entity) {
		if (entity == null) return null;
		return new TripStyleAssignmentDto(
				entity.getTrip().getId(),
				entity.getTripStyle().getId(),
				entity.getTripStyle().getName(),
				entity.getTripStyle().getDisplayName()
		);
	}
}

