package com.tripapp.backend.cities;

import org.mapstruct.*;

import java.util.List;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = MappingConstants.ComponentModel.SPRING)
public interface CityImageMapper {
	CityImage toEntity(CityDto cityDto);

	List<CityDto> toDto(List<CityImage> cityImageList);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	CityImage partialUpdate(CityDto cityDto, @MappingTarget CityImage cityImage);
}