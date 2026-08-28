package com.tripapp.backend.users;

import com.tripapp.backend.auth.OnboardRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Service interface for managing user-related operations.
 *
 * <p>This interface defines the contract for user management, crud operations for user details,
 * as well as role validation and updates.
 * Implementations of this interface should handle the business logic for these operations.</p>
 *
 * @see UserRepository
 * @see UserServiceImpl
 * @author Volkan Bayrak
 */
public interface UserService {

	/**
	 * First, it checks if the user is registered. If registered, returns {@linkplain UserOperationResult} {@code newUser = true}
	 * and user logs in back without a register query.
	 * <p>
	 *     If the user is not registered in DB, this method persists the new user.
	 * </p>
	 *
	 * @param usersDto the details of the user to be created, encapsulated in a {@link UsersDto} object
	 * @return a {@link UserOperationResult} object containing the details of the user whether just created or already was,
	 * and a {@linkplain UserOperationResult#isNewUser()} boolean, if it's true the refresh token will be generated,
	 * if it's false, the previous refresh tokens will invalidated first.
	 */
	UserOperationResult createUser(UsersDto usersDto);

	//todo: to be tested.
	@Transactional(readOnly = true)
	UsersDto fetchUserByProviderId(String providerId);

	Users fetchUserEntityByProviderId(String providerId);
	boolean checkUserExists(String providerId);

	/**
	 * Fetches the details of a user based on their provider ID.
	 *
	 * @param providerId the unique ID of the user provided by a third-party provider
	 * @return a {@link PublicUserDto} object containing the user's details for the REST APIs.
	 */

	PublicUserDto fetchPublicUserDetails(String providerId);

	/**
	 * Fetches a user entity with ALL related data eagerly loaded in a single optimized query.
	 * This includes: traveler styles, known languages, interests, trips, and visited countries.
	 * Use this method when you need complete user data to avoid N+1 query problems.
	 *
	 * @param providerId the unique ID of the user
	 * @return Users entity with all relationships loaded
	 */
	Users fetchUserEntityWithDetails(String providerId);

	List<ResponseUserPreviewProfile> fetchUsersByProviderIdToPreview(List<String> providerIdList);
	ResponseUserPreviewProfile fetchUserByProviderIdToPreview(String providerId);
	/**
	 * Fetches multiple users with ALL related data eagerly loaded in optimized queries.
	 * This prevents N+1 queries when loading user details for multiple users (e.g., in matching).
	 * Use this instead of calling fetchUserWithDetails() in a loop.
	 *
	 * @param providerIds list of provider IDs to fetch
	 * @return Map of providerId to Users entity with all relationships loaded
	 */
	Map<String, Users> fetchUsersWithDetailsBatch(List<String> providerIds);
		/**
		 * Updates the details of an existing user.
		 *
		 * @param onboardRequest an {@link OnboardRequest} object containing the updated user details
		 * @param providerId the unique ID of the user from JWT token
		 * @return {@code true} if the update was successful, {@code false} otherwise
		 */
	boolean processOnboardingUpdate(OnboardRequest onboardRequest, String providerId);

	/**
	 * Deletes a user based on their provider ID.
	 *
	 * @param providerId the unique ID of the user to be deleted
	 * @return {@code true} if the deletion was successful, {@code false} otherwise
	 */
	boolean deleteUser(String providerId);

	/**
	 * Updates the role of a user based on their provider ID.
	 *
	 * @param roleId the ID of the new role to assign to the user
	 * @param providerId the unique ID of the user whose role is to be updated
	 * @return the number of rows affected by the update
	 */
	int updateUserRole(Integer roleId, String providerId);

	/**
	 * Validates whether a user with the given provider ID has the specified role name.
	 *
	 * @param providerId the unique ID of the user
	 * @param roleName the name of the role to validate
	 * @return {@code true} if the user has the specified role, {@code false} otherwise
	 */
	boolean validateProviderIdAndRoleName(String providerId, String roleName);

	boolean saveUserAvatarUrl(String providerId, String url);

	String findUserAvatarUrl(String providerId);

	void deleteUserAvatarUrl(String providerId);

	EditUserDetailsDto editUserDetails(EditUserDetailsDto userDetailsDto, String providerId);

	SocialsDto createSocials(String providerId, SocialsDto dto);

	SocialsDto updateSocials(String providerId, SocialsDto dto);

	SocialsDto getSocials(String providerId);

	SocialsDto deleteSocialsSelectively(String providerId, SocialsDto dto);

}
