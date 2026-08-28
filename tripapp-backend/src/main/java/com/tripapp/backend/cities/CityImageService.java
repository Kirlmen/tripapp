package com.tripapp.backend.cities;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CityImageService {
	private final CityImageRepository cityRepository;

	// Not cached here because count is dynamic and changes per request.
	public CityDto fetchCityImage(String cityName, String countryCode, Integer count){
		// Try to find exact city match first
		var exactMatch = cityRepository.findCityImageByCityNameAndCountryCode(cityName, countryCode);

		if (exactMatch.isPresent()) {
			CityImage cityEntity = exactMatch.get();
			return new CityDto(
					cityEntity.getId(),
					cityEntity.getCityName(),
					cityEntity.getCountryCode(),
					cityEntity.getImageThumbnailUrl(),
					count
			);
		}

		// If no exact match, use fallback image but preserve original city name
		var fallback = cityRepository.findPreferredByCountryCodeAndCapitalOrTopDestination(countryCode, true, true);

		if (fallback.isPresent()) {
			CityImage fallbackEntity = fallback.get();
			return new CityDto(
					0, // No specific city ID since we're using fallback
					cityName, // Keep original city name
					countryCode,
					fallbackEntity.getImageThumbnailUrl(), // Use fallback image
					count
			);
		}

		// No image available at all - return city without image
		return new CityDto(0, cityName, countryCode, null, count);
	}
}
