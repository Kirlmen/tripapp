package com.tripapp.backend.cities;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CityImageRepository extends JpaRepository<CityImage, Integer> {

	Optional<CityImage> findCityImageByCityNameAndCountryCode(String cityName, String countryCode);

	@Query("select ci from CityImage ci where ci.countryCode = :countryCode AND " +
			"(ci.isCapital = :isCapital OR ci.isTopDestination = :isTopDestination) " +
			"ORDER BY ci.isCapital DESC, ci.isTopDestination DESC, ci.id ASC " +
			"LIMIT 1")
	Optional<CityImage> findPreferredByCountryCodeAndCapitalOrTopDestination(
			String countryCode,
			boolean isCapital,
			boolean isTopDestination
	);
}
