package com.tripapp.backend.users;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for UserKnownLanguages entity.
 * Provides data access methods for managing user language associations.
 *
 * @author Volkan Bayrak
 */
@Repository
public interface UserKnownLanguagesRepo extends JpaRepository<UserKnownLanguages, Integer> {

	/**
	 * Finds all known languages for a specific user by their provider ID.
	 *
	 * @param providerId Unique identifier of User
	 * @return List of UserKnownLanguages entities belonging to the user
	 */
	List<UserKnownLanguages> findAllByUserProviderId_ProviderId(String providerId);

}
