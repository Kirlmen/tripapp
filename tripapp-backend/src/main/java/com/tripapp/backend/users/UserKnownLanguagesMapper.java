package com.tripapp.backend.users;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper interface for UserKnownLanguages entity.
 * Handles conversion between entity and DTO representations.
 *
 * @author Volkan Bayrak
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserKnownLanguagesMapper {

	/**
	 * Converts UserKnownLanguages entity to response DTO.
	 * Maps 'languages' field to 'language' in the DTO.
	 *
	 * @param entity UserKnownLanguages entity to convert
	 * @return ResponseUserKnownLanguages DTO with mapped data
	 */
	@Mapping(target = "language", source = "languages")
	ResponseUserKnownLanguages toResponseDto(UserKnownLanguages entity);
}

