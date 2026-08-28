package com.tripapp.backend.users.styles.trip;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO for trip style information.
 * Used to return trip style data without exposing the entity directly.
 *
 * @author Volkan Bayrak
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
		description = "Trip style blueprint defining a category of trip experience. " +
				"Trip styles are predefined and help categorize trips for filtering and matching purposes. " +
				"Examples include Backpacking Style, Museum Crawler, Night Life, Nomad Style, and Freemium.",
		example = """
				{
				  "id": 1,
				  "name": "BACKPACKING_STYLE",
				  "displayName": "Backpacking Style",
				  "description": "Budget-friendly travel with a focus on authentic experiences and adventure"
				}
				"""
)
public record TripStyleDto(
		@Schema(
				description = "Unique identifier for the trip style",
				example = "1"
		)
		Integer id,

		@Schema(
				description = "Internal system name for the trip style. Typically uppercase with underscores.",
				example = "BACKPACKING_STYLE"
		)
		String name,

		@Schema(
				description = "Human-readable display name shown to users",
				example = "Backpacking Style"
		)
		String displayName,

		@Schema(
				description = "Detailed description of what this trip style represents",
				example = "Budget-friendly travel with a focus on authentic experiences and adventure"
		)
		String description
) {
	/**
	 * Converts a TripStyles entity to a DTO.
	 *
	 * @param entity the TripStyles entity to convert
	 * @return TripStyleDto or null if entity is null
	 */
	public static TripStyleDto fromEntity(TripStyles entity) {
		if (entity == null) return null;
		return new TripStyleDto(
				entity.getId(),
				entity.getName(),
				entity.getDisplayName(),
				entity.getDescription()
		);
	}
}


