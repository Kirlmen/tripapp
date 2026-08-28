package com.tripapp.backend.trips;

import com.tripapp.backend.cities.CityDto;
import com.tripapp.backend.cities.CityImageMapper;
import com.tripapp.backend.cities.CityImageService;
import com.tripapp.backend.shared.constants.AppConstants;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.styles.trip.ResponseTripStyle;
import com.tripapp.backend.users.styles.trip.TripStyleAssignments;
import com.tripapp.backend.users.styles.trip.TripStyleService;
import com.tripapp.backend.users.styles.trip.TripStyles;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.tripapp.backend.shared.constants.AppConstants.TRIPS_CACHE_NAME;

/**
 * Service layer for managing trip operations.
 * Handles business logic for trip CRUD operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TripsService {
	private final TripsRepository tripsRepository;
	private final TripsMapper mapper;
	private final TripStyleService styleService;
	private final CityImageService cityImageService;

	/**
	 * Retrieves all trips for a user filtered by status.
	 *
	 * @param providerId the user's provider ID
	 * @param status     the trip status to filter by
	 * @return list of trips matching the status
	 * @throws TripsCrudException if retrieval fails
	 */
	@Cacheable(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId + ':' + (#status == null ? 'PLANNED' : #status)")
	public List<ResponseTrips> fetchTripsByProviderId(String providerId, TripsStatus status) {
		if (status == null) {status = TripsStatus.PLANNED;}
		try {
			return tripsRepository.findAllByProviderIdAndStatus(providerId, status)
					.stream()
					.map(trips -> {
						List<ResponseTripStyle> styleList = trips.getTripStyleAssignments()
								.stream().map(mapper::toResponseTripStyleDto)
								.toList();
						return mapper.toResponseTripDto(trips, styleList);
					})
					.toList();
		} catch (Exception e) {
			throw new TripsCrudException(ErrorCode.TRIP_CRUD_EXCEPTION, e.getMessage());
		}
	}

	/**
	 * Retrieves all trips for a user ordered by start date.
	 *
	 * @param providerId the user's provider ID
	 * @return list of all trips sorted by start date
	 * @throws TripsCrudException if retrieval fails
	 */
	@Cacheable(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId")
	public List<ResponseTrips> fetchTripsByProviderId(String providerId) {
		try {
			return tripsRepository.findAllByProviderIdOrderByStartDateAsc(providerId)
					.stream()
					.map(trips -> {
						List<ResponseTripStyle> styleList = trips.getTripStyleAssignments()
								.stream().map(mapper::toResponseTripStyleDto)
								.toList();
						return mapper.toResponseTripDto(trips, styleList);
					})
					.toList();
		} catch (Exception e) {
			throw new TripsCrudException(ErrorCode.TRIP_CRUD_EXCEPTION, e.getMessage());
		}
	}

	@Cacheable(value = TRIPS_CACHE_NAME, key = "'TRIP:' + #id")
	public ResponseTrips getTripByTripId(Integer id) {
		Trips entity = tripsRepository.findWithTripStyleAssignmentsById(id).orElseThrow(
				() -> new GeneralException(ErrorCode.TRIP_NOT_FOUND)
		);
		return mapper.toResponseTripDto(entity);
	}

	@Transactional
	@CachePut(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId")
	@Caching(evict = {
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchPublicProfileData:' + #providerId"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchProfileData:' + #providerId")
	})
	public List<ResponseTrips> saveTrips(RequestTripsList request, String providerId) {

		List<ResponseTrips> result = new ArrayList<>();

		for (RequestTrips dto : request.tripsList()) {
			Trips trip = mapper.toTripsEntity(dto);
			trip.setProviderId(providerId);
			tripsRepository.save(trip);

			List<ResponseTripStyle> list = createStyleAssignments(trip, dto.tripStyleIds());

			result.add(mapper.toResponseTripDto(trip, list));
		}
		return result;
	}

	/**
	 * Updates an existing trip for a user.
	 * If the request contains tripStyleId, existing trip styles will be completely replaced.
	 * If tripStyleId is null, existing styles remain unchanged.
	 *
	 * @param requestDto the trip data to update (includes optional trip style IDs)
	 * @return updated trip with current or updated styles
	 * @throws TripsCrudException if update fails
	 */
	@Transactional
	//todo: everybody can update anybody's trip as long as they know the trip id. fix..
	@Caching(evict = {
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'TRIP:' + #requestDto.id()"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchPublicProfileData:' + #providerId"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchProfileData:' + #providerId")
	})
	public ResponseTrips updateTrip(RequestPatchTrips requestDto, String providerId) {
		try {
			Trips tripEntity = tripsRepository.getReferenceById(requestDto.id());
			mapper.updateTripFromDto(requestDto, tripEntity);
			tripsRepository.save(tripEntity);

			List<ResponseTripStyle> responseTripStyles;
			if (requestDto.tripStyleId() != null) {
				List<TripStyleAssignments> styleEntities = styleService.updateTripStyles(requestDto);
				responseTripStyles = mapper.toResponseTripStyleDto(styleEntities);
			} else {
				responseTripStyles = tripEntity.getTripStyleAssignments()
						.stream()
						.map(mapper::toResponseTripStyleDto)
						.toList();
			}

			return mapper.toResponseTripDto(tripEntity, responseTripStyles);
		} catch (Exception e) {
			throw new TripsCrudException(ErrorCode.TRIP_CRUD_EXCEPTION, e.getMessage());
		}
	}

	/**
	 * Deletes all trips for a user.
	 * Evicts all trip-related caches including status-specific list caches and profile caches.
	 *
	 * @param providerId the user's provider ID
	 * @throws TripsCrudException if deletion fails
	 */
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId"),
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId + ':PLANNED'"),
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId + ':COMPLETED'"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchPublicProfileData:' + #providerId"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchProfileData:' + #providerId")
	})
	public void deleteTrips(String providerId) {
		try {
			tripsRepository.deleteTripsByProviderId(providerId);
		} catch (Exception e) {
			throw new TripsCrudException(ErrorCode.TRIP_CRUD_EXCEPTION, e.getMessage());
		}
	}

	/**
	 * Deletes a single trip by ID.
	 * Evicts all related caches including profile caches to prevent stale data.
	 *
	 * @param id Trip ID to delete
	 * @param providerId Provider ID of the trip owner (for cache eviction)
	 */
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'TRIP:' + #id"),
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId"),
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId + ':PLANNED'"),
			@CacheEvict(value = TRIPS_CACHE_NAME, key = "'LIST:' + #providerId + ':COMPLETED'"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchPublicProfileData:' + #providerId"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchProfileData:' + #providerId")
	})
	public void deleteTrip(int id, String providerId) {
		try {
			tripsRepository.deleteById(id);
		} catch (Exception e) {
			throw new TripsCrudException(ErrorCode.TRIP_CRUD_EXCEPTION, e.getMessage());
		}
	}

	public List<Trips> findTripsByCityCountryAndStatus(String cityName, String countryCode, TripsStatus status) {
		return tripsRepository.findAllByCityAndCountryCodeAndStatus(cityName, countryCode, status);
	}

	public List<Trips> findOverlappingTrips(String cityName, String countryCode, TripsStatus status, LocalDate startDate, LocalDate endDate) {
		return tripsRepository.findOverlappingTrips(cityName, countryCode, status, startDate, endDate);
	}

	@Cacheable(value = AppConstants.HOME_CITIES_CACHE_NAME, key = "#root.methodName")
	public List<CityDto> findPopularCities() {
		return tripsRepository.findPopularTrips().stream()
				.map(p -> cityImageService.fetchCityImage(p.getCity(), p.getCountryCode(), p.getCount()))
				.toList();
	}

	/**
	 * Retrieves trending cities based on recently created PLANNED trips.
	 * Filters trips created within the specified number of days and aggregates by city.
	 *
	 * @param limit number of days to look back for trending analysis
	 * @return list of trending cities with their trip counts
	 */
	@Cacheable(value = AppConstants.HOME_CITIES_CACHE_NAME, key = "#root.methodName")
	public List<CityDto> findTrendingCities(Integer limit) {
		OffsetDateTime filterTime = OffsetDateTime.now().minus(Duration.ofDays(limit));
		return tripsRepository.findTrendingTrips(filterTime).stream()
				.map(p -> cityImageService.fetchCityImage(p.getCity(), p.getCountryCode(), p.getCount()))
				.toList();
	}


	private List<ResponseTripStyle> createStyleAssignments(Trips trip, List<Integer> ids) {
		if (ids == null || ids.isEmpty()) return null;

		List<ResponseTripStyle> list = new ArrayList<>();

		for (Integer id : ids) {
			TripStyles style = styleService.getReference(id);
			TripStyleAssignments entity = TripStyleAssignments.of(trip, style);
			ResponseTripStyle dto = mapper.toResponseTripStyleDto(styleService.saveStyleAssignment(entity));
			list.add(dto);
		}
		return list;
	}

}