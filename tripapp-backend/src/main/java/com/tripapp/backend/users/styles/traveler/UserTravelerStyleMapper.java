package com.tripapp.backend.users.styles.traveler;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;


@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserTravelerStyleMapper {

	@Mapping(target = "userProviderId", source = "user.providerId")
	@Mapping(target = "styleId", source = "travelerStyle.id")
	ResponseUserTravelerStyle toResponseTravelerStyleDto(UserTravelerStyles entity);
}
