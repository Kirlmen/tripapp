package com.tripapp.backend.profile;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct library Mapper interface.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface VisitedCountryMapper {


	/**
	 * Maps a RequestCountryCodes object and a providerId to a VisitedCountry entity.
	 *
	 * @param request    The RequestCountryCodes object containing the country code to be mapped.
	 * @param providerId The provider ID to be assigned to the VisitedCountry entity.
	 * @return A VisitedCountry entity with the mapped country code and provider ID.
	 */
	// Maps while setting providerId for each country code index.
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "markedAt", ignore = true)
	@Mapping(target = "providerId", source = "providerId")
	@Mapping(target = "countryCode", source = "request.countryCode")
	VisitedCountry toEntity(RequestCountryCodes request, String providerId);

}
