package com.tripapp.backend.users.styles.traveler;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Traveler style information")
public record TravelerStyleDto(Integer id, String name, String displayName, String description) {
	public static TravelerStyleDto fromEntity(TravelerStyles entity) {
		if (entity == null) return null;
		return new TravelerStyleDto(entity.getId(), entity.getName(), entity.getDisplayName(), entity.getDescription());
	}
}
