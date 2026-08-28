package com.tripapp.backend.users.styles.trip;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TripStyleAssignmentsMapper {

	TripStyleAssignmentsId toEntity(RequestTripStyleAssignment dto);
}
