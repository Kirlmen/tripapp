package com.tripapp.backend.social.location;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserLocationRepository extends JpaRepository<UserLocation, String> {

	/**
	 * Upsert (insert or update) user's location.
	 * <p>
	 * Note: nativeQuery = true required because this uses PostGIS + ON CONFLICT.
	 */
	@Modifying(clearAutomatically = true)
	@Query(value = """
        INSERT INTO user_location(provider_id, location, updated_at)
        VALUES (:pid, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326), NOW())
        ON CONFLICT (provider_id)
        DO UPDATE SET location = EXCLUDED.location, updated_at = NOW()
        """, nativeQuery = true)
	int upsertLocation(
			@Param("pid") String providerId,
			@Param("lon") double longitude,
			@Param("lat") double latitude
	);

	@Query(value = """
        SELECT *
        FROM user_location
        WHERE ST_DWithin(
            location,
            ST_SetSRID(ST_MakePoint(:lon, :lat), 4326),
            :radiusMeters
        )
        AND provider_id <> :selfId
        """, nativeQuery = true)
	List<UserLocation> findWithinRadius(
			@Param("lon") double longitude,
			@Param("lat") double latitude,
			@Param("radiusMeters") double radiusMeters,
			@Param("selfId") String selfProviderId
	);
}