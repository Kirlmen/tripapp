package com.tripapp.backend.home;

import com.tripapp.backend.cities.CityDto;
import com.tripapp.backend.shared.constants.AppConstants;
import com.tripapp.backend.trips.TripsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HomeService {
	private final TripsService tripsService;

	protected List<CityDto> getPopularCities(){
		return tripsService.findPopularCities();
	}

	protected List<CityDto> getTrendingCities(){

		return tripsService.findTrendingCities(AppConstants.LIMIT_TRENDING_CITIES_DURATION);
	}
}
