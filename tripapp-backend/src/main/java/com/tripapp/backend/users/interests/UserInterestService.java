package com.tripapp.backend.users.interests;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.Users;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.tripapp.backend.shared.constants.AppConstants.INTERESTS_CACHE_KEY;
import static com.tripapp.backend.shared.constants.AppConstants.STYLES_CACHE_NAME;

/**
 * Service for managing user interests.
 * Handles CRUD operations for user interest assignments.
 */
@Service
@RequiredArgsConstructor
public class UserInterestService {
	private final InterestRepository interestRepository;
	private final UserInterestAssignmentRepository userInterestAssignmentRepository;
	private final UserInterestMapper mapper;
	private final EntityManager em;

	/**
	 * Retrieves all available interest blueprints.
	 *
	 * @return list of all interests
	 */
	@Cacheable(value = STYLES_CACHE_NAME, key = INTERESTS_CACHE_KEY)
	public List<Interest> getAllInterests() {
		return interestRepository.findAllByOrderByIdAsc();
	}

	/**
	 * Retrieves all interests assigned to a specific user.
	 *
	 * @param providerId the user's provider ID
	 * @return list of user interest assignments
	 */
	public List<ResponseUserInterest> getUserInterests(String providerId) {
		return userInterestAssignmentRepository.findAllByUser_ProviderId(providerId).stream()
				.map(mapper::toResponseUserInterestDto)
				.toList();
	}

	/**
	 * Assigns new interests to a user.
	 * Does not remove existing interest assignments.
	 *
	 * @param dto request containing interest IDs to assign
	 * @param providerId the user's provider ID
	 * @return list of created interest assignments
	 */
	public List<ResponseUserInterest> saveUserInterests(RequestUserInterest dto, String providerId) {
		List<UserInterestAssignment> entityList = dto.interestIds().stream()
				.map(id -> {
					Users userE = em.getReference(Users.class, providerId);
					Interest interestE = em.getReference(Interest.class, id);
					return UserInterestAssignment.of(userE, interestE);
				})
				.toList();
		return userInterestAssignmentRepository.saveAllAndFlush(entityList).stream()
				.map(mapper::toResponseUserInterestDto)
				.toList();
	}

	/**
	 * Deletes specific interest assignments from a user.
	 *
	 * @param dto request containing interest IDs to remove
	 * @param providerId the user's provider ID
	 */
	public void deleteUserInterests(RequestUserInterest dto, String providerId) {
		List<UserInterestAssignmentId> idList = dto.interestIds().stream()
				.map(id -> new UserInterestAssignmentId(providerId, id))
				.toList();
		try {
			userInterestAssignmentRepository.deleteAllById(idList);
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.USER_INTEREST_DELETE_FAILED);
		}
	}

	/**
	 * Replaces all user interest assignments with a new set.
	 * Removes interests not in the new list and adds interests that don't exist yet.
	 *
	 * @param dto request containing the complete list of interest IDs
	 * @param providerId the user's provider ID
	 * @return list of updated interest assignments
	 */
	public List<ResponseUserInterest> updateUserInterests(RequestUserInterest dto, String providerId) {
		List<Integer> dbIds = userInterestAssignmentRepository.findAllByUser_ProviderId(providerId).stream()
				.map(assignment -> assignment.getInterest().getId())
				.toList();

		if (dbIds.isEmpty()) {
			return saveUserInterests(dto, providerId);
		}

		List<UserInterestAssignmentId> listToDelete = dbIds.stream()
				.filter(id -> !dto.interestIds().contains(id))
				.map(id -> new UserInterestAssignmentId(providerId, id))
				.toList();

		List<UserInterestAssignment> listToSave = dto.interestIds().stream()
				.filter(id -> !dbIds.contains(id))
				.map(id -> {
					Users userE = em.getReference(Users.class, providerId);
					Interest interestE = em.getReference(Interest.class, id);
					return UserInterestAssignment.of(userE, interestE);
				})
				.toList();

		try {
			userInterestAssignmentRepository.deleteAllById(listToDelete);
			return userInterestAssignmentRepository.saveAllAndFlush(listToSave).stream()
					.map(mapper::toResponseUserInterestDto)
					.toList();
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.USER_INTEREST_UPDATE_FAILED);
		}
	}

}
