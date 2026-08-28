package com.tripapp.backend.shared.config;

import com.tripapp.backend.cities.CityDto;
import com.tripapp.backend.shared.constants.AppConstants;
import com.tripapp.backend.trips.TripsService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CaffeineCacheWarmer implements CommandLineRunner {
	private final CacheManager cacheManager;
	private final TripsService tripsService;

	@Override
	public void run(String... args) {
		Cache homeCitiesCache = cacheManager.getCache(AppConstants.HOME_CITIES_CACHE_NAME);

		if(homeCitiesCache != null){
			List<CityDto> popularCities = tripsService.findPopularCities();
			List<CityDto> trendingCities = tripsService.findTrendingCities(AppConstants.LIMIT_TRENDING_CITIES_DURATION);
			homeCitiesCache.put("findPopularCities", popularCities);
			homeCitiesCache.put("findTrendingCities", trendingCities);
		}
	}
}
