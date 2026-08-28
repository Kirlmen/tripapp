package com.tripapp.backend.users;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service for managing user known languages.
 * Handles CRUD operations for languages that a user speaks or understands.
 *
 * @author Volkan Bayrak
 */
@Service
@RequiredArgsConstructor
public class UserKnownLanguagesService {
	private final UserKnownLanguagesRepo knownLanguagesRepo;
	private final UserKnownLanguagesMapper mapper;
	private final EntityManager em;

	/**
	 * Retrieves all known languages for a specific user.
	 *
	 * @param providerId Unique identifier of User
	 * @return List of user's known languages as response DTOs
	 */
	public List<ResponseUserKnownLanguages> getUserKnownLanguages(String providerId) {
		return knownLanguagesRepo.findAllByUserProviderId_ProviderId(providerId).stream()
				.map(mapper::toResponseDto)
				.toList();
	}

	/**
	 * Saves new known languages for a user.
	 * Creates entity references and persists them to the database.
	 *
	 * @param dto RequestUserKnownLanguages containing list of language names to add
	 * @param providerId Unique identifier of User
	 * @return List of newly saved languages as response DTOs
	 */
	public List<ResponseUserKnownLanguages> saveUserKnownLanguages(RequestUserKnownLanguages dto, String providerId) {
		List<UserKnownLanguages> entityList = dto.languages().stream()
				.map(language -> {
					Users userE = em.getReference(Users.class, providerId);
					return UserKnownLanguages.of(userE, language);
				})
				.toList();
		return knownLanguagesRepo.saveAllAndFlush(entityList).stream()
				.map(mapper::toResponseDto)
				.toList();
	}

	/**
	 * Deletes specific known languages for a user.
	 * Finds matching language entities by name and removes them from the database.
	 *
	 * @param dto RequestUserKnownLanguages containing list of language names to remove
	 * @param providerId Unique identifier of User
	 * @throws RuntimeException if deletion fails
	 */
	public void deleteUserKnownLanguages(RequestUserKnownLanguages dto, String providerId) {
		List<Integer> idsToDelete = knownLanguagesRepo.findAllByUserProviderId_ProviderId(providerId).stream()
				.filter(entity -> dto.languages().contains(entity.getLanguages()))
				.map(UserKnownLanguages::getId)
				.toList();
		try {
			knownLanguagesRepo.deleteAllById(idsToDelete);
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.USER_LANGUAGE_DELETE_FAILED);
		}
	}

	/**
	 * Updates (replaces) all known languages for a user.
	 * Performs a diff operation:
	 * <ul>
	 *   <li>Removes languages that exist in DB but not in the new list</li>
	 *   <li>Adds languages that exist in the new list but not in DB</li>
	 *   <li>Keeps unchanged languages as-is</li>
	 * </ul>
	 *
	 * @param dto RequestUserKnownLanguages containing the new complete list of languages
	 * @param providerId Unique identifier of User
	 * @return List of newly added languages as response DTOs
	 * @throws GeneralException if no existing languages found for the user
	 * @throws RuntimeException if update operation fails
	 */
	public List<ResponseUserKnownLanguages> updateUserKnownLanguages(RequestUserKnownLanguages dto, String providerId) {
		List<String> dbLanguages = knownLanguagesRepo.findAllByUserProviderId_ProviderId(providerId).stream()
				.map(UserKnownLanguages::getLanguages)
				.toList();

		if (dbLanguages.isEmpty()) {
			return saveUserKnownLanguages(dto, providerId);
		}

		List<Integer> listToDelete = knownLanguagesRepo.findAllByUserProviderId_ProviderId(providerId).stream()
				.filter(entity -> !dto.languages().contains(entity.getLanguages()))
				.map(UserKnownLanguages::getId)
				.toList();

		List<UserKnownLanguages> listToSave = dto.languages().stream()
				.filter(language -> !dbLanguages.contains(language))
				.map(language -> {
					Users userE = em.getReference(Users.class, providerId);
					return UserKnownLanguages.of(userE, language);
				})
				.toList();

		try {
			knownLanguagesRepo.deleteAllById(listToDelete);
			return knownLanguagesRepo.saveAllAndFlush(listToSave).stream()
					.map(mapper::toResponseDto)
					.toList();
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.USER_LANGUAGE_UPDATE_FAILED);
		}
	}
}
