package com.tripapp.backend.social.location;

import org.mapstruct.*;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = MappingConstants.ComponentModel.SPRING)
public interface UserLocationMapper {
	UserLocation toEntity(ResponseNearbyLocationDto responseNearbyLocationDto);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	UserLocation partialUpdate(ResponseNearbyLocationDto responseNearbyLocationDto, @MappingTarget UserLocation userLocation);

	default ResponseNearbyLocationDto toDto(UserLocation userLocation){
		if (userLocation == null) { return null; }
		return  new ResponseNearbyLocationDto(
						null,
						userLocation.getLocation().getX(),
						userLocation.getLocation().getY(),
						userLocation.getUpdatedAt() );
	}
}