package com.tripapp.backend.social.location;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.ResponseUserPreviewProfile;
import com.tripapp.backend.users.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.tripapp.backend.shared.constants.AppConstants.CONNECTION_STATUS_CACHE_NAME;

/**
 * Service for managing user location data and proximity queries.
 * <p>
 * Handles location updates and finding nearby online users within a specified radius.
 * Uses PostGIS for geospatial queries and caching for online status.
 *
 * @author Volkan Bayrak
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LocationService {
	private final UserLocationRepository locationRepository;
	private final UserService userService;
	private final CacheManager cacheManager;

	/**
	 * Updates or inserts a user's location coordinates.
	 * <p>
	 * Uses an upsert operation to either insert a new location or update an existing one.
	 * Validates that the database operation was successful.
	 *
	 * @param providerId The unique provider ID of the user
	 * @param longitude  The longitude coordinate (must be between -180 and 180)
	 * @param latitude   The latitude coordinate (must be between -90 and 90)
	 * @throws GeneralException if the location update fails
	 */
	@Transactional
	public void update(String providerId, double longitude, double latitude) {
		int upRows = locationRepository.upsertLocation(providerId, longitude, latitude);
		if(upRows <= 0){
			log.error("Location upsert failed for user: {}, coordinates: ({}, {})", providerId, longitude, latitude);
			throw new GeneralException(ErrorCode.LOCATION_UPDATE_FAILED);
		}
		log.debug("Location updated for user: {}", providerId);
	}

	/**
	 * Retrieves all online users within a specified radius of given coordinates.
	 * <p>
	 * Performs a geospatial query to find nearby users, then filters to only include
	 * users who are currently online (present in the connection status cache).
	 * Returns an empty list if no online users are found nearby.
	 *
	 * @param providerId The provider ID of the requesting user (excluded from results)
	 * @param longitude  The center longitude coordinate
	 * @param latitude   The center latitude coordinate
	 * @param radius     The search radius in meters
	 * @return List of nearby online users with their locations, or empty list if none found
	 */
	@Transactional(readOnly = true)
	public List<ResponseNearbyLocationDto> getUsersInRadius(String providerId, double longitude, double latitude, double radius){
		Cache cache = cacheManager.getCache(CONNECTION_STATUS_CACHE_NAME);
		List<UserLocation> nearby = locationRepository.findWithinRadius(longitude, latitude, radius, providerId);

		List<ResponseNearbyLocationDto> onlineNearby = nearby.stream()
				.filter(loc -> {
					assert cache != null;
					var cachedStatus = cache.get(loc.getProviderId());
					return cachedStatus != null;
				})
				.map(loc -> {
					ResponseUserPreviewProfile userProfile = userService.fetchUserByProviderIdToPreview(loc.getProviderId());
					return new ResponseNearbyLocationDto(
							userProfile,
							loc.getLocation().getX(),
							loc.getLocation().getY(),
							loc.getUpdatedAt()
					);
				})
				.toList();

		log.debug("Found {} online users nearby (filtered from {} total)", onlineNearby.size(), nearby.size());
		return onlineNearby; // Return empty list if no users found - not an error condition
	}
}
