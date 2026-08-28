package com.tripapp.backend.users.interests;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * MapStruct mapper for converting between UserInterestAssignment entity and DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserInterestMapper {

	/**
	 * Converts UserInterestAssignment entity to ResponseUserInterest DTO.
	 *
	 * @param assignment the user interest assignment entity
	 * @return response DTO containing user provider ID and interest ID
	 */
	@Mapping(target = "userProviderId", source = "user.providerId")
	@Mapping(target = "interestId", source = "interest.id")
	ResponseUserInterest toResponseUserInterestDto(UserInterestAssignment assignment);
}

