package com.tripapp.backend.trips;

import com.tripapp.backend.users.styles.trip.ResponseTripStyle;
import com.tripapp.backend.users.styles.trip.TripStyleAssignments;
import org.mapstruct.*;

import java.util.List;

/**
 * MapStruct mapper for converting between Trip entities and DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TripsMapper {

	/**
	 * Converts a ResponseTripDto to a Trips entity.
	 * Ignores system-managed fields like id, timestamps, and providerId.
	 * Trip styles are managed separately through the service layer.
	 *
	 * @param dto the DTO to convert
	 * @return the entity
	 */
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "providerId", ignore = true)
	@Mapping(target = "tripStyleAssignments", ignore = true)
	@BeanMapping(
			nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
			ignoreUnmappedSourceProperties  = "tripStyleIds"
	)
	Trips toTripsEntity(RequestTrips dto);

	/**
	 * Converts a Trips entity to a ResponseTripDto.
	 *
	 * @param entity the entity to convert
	 * @return the DTO
	 */
	@Mapping(target = "styles", source = "tripStyleAssignments")
	ResponseTrips toResponseTripDto(Trips entity);

	default ResponseTrips toResponseTripDto(Trips entity,
	                                        List<ResponseTripStyle> styles) {
		ResponseTrips dto = toResponseTripDto(entity);   // call generated method
		return new ResponseTrips(
				dto.id(),
				dto.countryCode(),
				dto.city(),
				dto.startDate(),
				dto.endDate(),
				dto.status(),
				styles                      // attach the list
		);
	}
		/**
		 * Updates an existing trip entity with non-null values from a DTO.
		 * System-managed fields are not updated.
		 * Trip styles are managed separately through the service layer.
		 *
		 * @param dto the DTO containing updated values
		 * @param entity the entity to update
		 */
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "providerId", ignore = true)
	@Mapping(target = "tripStyleAssignments", ignore = true)
	@BeanMapping(
			nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
	)
	void updateTripFromDto(RequestPatchTrips dto, @MappingTarget Trips entity);

	@Mappings({
			@Mapping(target = "id",          source = "tripStyle.id"),
			@Mapping(target = "name",        source = "tripStyle.name"),
			@Mapping(target = "displayName", source = "tripStyle.displayName")
	})
	ResponseTripStyle toResponseTripStyleDto(TripStyleAssignments assignment);
	List<ResponseTripStyle> toResponseTripStyleDto(List<TripStyleAssignments> assignments);
}
