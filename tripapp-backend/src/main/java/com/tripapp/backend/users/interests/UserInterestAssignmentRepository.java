package com.tripapp.backend.users.interests;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for UserInterestAssignment entity.
 * Provides database access for user-interest relationships.
 */
@Repository
public interface UserInterestAssignmentRepository extends JpaRepository<UserInterestAssignment, UserInterestAssignmentId> {

	/**
	 * Finds all interest assignments for a specific user.
	 *
	 * @param providerId the user's provider ID
	 * @return list of user interest assignments
	 */
	List<UserInterestAssignment> findAllByUser_ProviderId(String providerId);

}

