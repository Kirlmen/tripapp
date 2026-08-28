package com.tripapp.backend.profile;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VisitedCountryRepository extends JpaRepository<VisitedCountry, Integer> {

	//todo: JpaRepository automatically maps to desired dto. reformat needed.
	/**
	 * Creates a List of Country codes saved for the User.
	 * @param providerId Unique identifier of the User.
	 * @return List of Country Codes.
	 */
	@Query("select v.countryCode from VisitedCountry v where v.providerId = :providerId")
	Optional<List<String>> findCountryCodesByProviderId(@Param("providerId")String providerId);

	/**
	 * Deletes the Visited countries belongs to a certain user.
	 * @param providerId Unique identifier of the User.
	 * @param countryCodes Visited Country's country codes defined by IOS MapKit.
	 * @return deleted row count.
	 */
	@Modifying
	Integer deleteByProviderIdAndCountryCodeIn(String providerId, Collection<String> countryCodes);
}
