package com.tripapp.backend.trips;

import com.tripapp.backend.cities.CityCountProjection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Trip database operations.
 * Provides CRUD and query methods for trip data.
 */
@Repository
interface TripsRepository extends JpaRepository<Trips, Integer> {

	/**
	 * Finds all trips for a user with a specific status.
	 *
	 * @param providerId the user's provider ID
	 * @param status     the trip status
	 * @return list of matching trips
	 */
	List<Trips> findAllByProviderIdAndStatus(String providerId, TripsStatus status);

	/**
	 * Finds all trips for a user ordered by start date ascending.
	 *
	 * @param providerId the user's provider ID
	 * @return list of trips sorted by start date
	 */
	@EntityGraph(attributePaths = {
			"tripStyleAssignments",          // TripStyleAssignments
			"tripStyleAssignments.tripStyle" // go one level deeper to TripStyles
	})
	List<Trips> findAllByProviderIdOrderByStartDateAsc(String providerId);

	@EntityGraph(attributePaths = "tripStyleAssignments")
	Optional<Trips> findWithTripStyleAssignmentsById(Integer id);

	List<Trips> findAllByCityAndCountryCodeAndStatus(String city, String countryCode, TripsStatus status);

	@Query("""
       select t from Trips t
       where t.city         = :city
         and t.countryCode  = :country
         and t.status       = :status
         and t.startDate   <= :end
         and t.endDate     >= :start
       """)
	List<Trips> findOverlappingTrips(@Param("city")        String city,
	                                 @Param("country")     String countryCode,
	                                 @Param("status")      TripsStatus status,
	                                 @Param("start")       LocalDate startDate,
	                                 @Param("end")         LocalDate endDate);

	/* Deletes all trips for a user.
	 *
	 * @param providerId the user's provider ID
	 */
	@Modifying
	void deleteTripsByProviderId(String providerId);

	@Query(value = """
			SELECT TRIM(city) as city, country_code as countryCode, CAST(COUNT(*) AS int) as count
			FROM trips
			WHERE status = 'PLANNED' AND created_at > :date
			GROUP BY LOWER(TRIM(city)), country_code, TRIM(city)
			ORDER BY COUNT(*) DESC
			LIMIT 10
			""", nativeQuery = true)
	List<CityCountProjection> findTrendingTrips(@Param("date") OffsetDateTime date);

	/**
	 * Finds the top 10 most popular cities based on the number of PLANNED trips.
	 *
	 * @return list of popular cities with trip counts
	 */
	@Query(value = """
			SELECT TRIM(city) as city, country_code as countryCode, CAST(COUNT(*) AS int) as count
			FROM trips
			WHERE status = 'PLANNED'
			GROUP BY LOWER(TRIM(city)), country_code, TRIM(city)
			ORDER BY COUNT(*) DESC
			LIMIT 10
			""", nativeQuery = true)
	List<CityCountProjection> findPopularTrips();
}