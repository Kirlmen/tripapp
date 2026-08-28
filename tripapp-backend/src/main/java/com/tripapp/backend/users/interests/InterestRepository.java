package com.tripapp.backend.users.interests;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for Interest entity.
 * Provides database access for interest blueprints.
 */
@Repository
public interface InterestRepository extends JpaRepository<Interest, Integer> {

	/**
	 * Retrieves all interests ordered by ID in ascending order.
	 *
	 * @return list of all interests sorted by ID
	 */
	List<Interest> findAllByOrderByIdAsc();

}

