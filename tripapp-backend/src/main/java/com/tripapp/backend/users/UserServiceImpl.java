package com.tripapp.backend.users;

import com.tripapp.backend.auth.AuthConstants;
import com.tripapp.backend.auth.OnboardRequest;
import com.tripapp.backend.auth.exceptions.OnboardException;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.shared.exception.ResourceNotFoundException;
import com.tripapp.backend.users.exceptions.UserAlreadyRegisteredException;
import com.tripapp.backend.users.exceptions.UserNotFoundException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@linkplain UserService} implementation class. Holds the business logic related to {@linkplain Users} entity.
 *
 * @author Volkan Bayrak
 * @see UserService
 */
@Service
@Slf4j
@AllArgsConstructor
class UserServiceImpl implements UserService {
	private final UserRepository userRepository;
	private final AuthorityRepository authorityRepository;
	private final UsersMapper usersMapper;

	/**
	 * Creates a new user or updates the last login time if the user already exists.
	 * Also sets the name of the user to Anonymous if the name is null and gives the role of ONBOARDING when the user is saved.
	 * Database exceptions (DataAccessException, DataIntegrityViolationException) are handled by GlobalExceptionHandler.
	 *
	 * @param usersDto The details of the user to be created, encapsulated in a {@link UsersDto} object.
	 * @return A {@link UserOperationResult} containing the user details and a flag indicating if the user was newly created.
	 * @throws UserAlreadyRegisteredException If the email is already registered with a different provider
	 */
	@Transactional
	public UserOperationResult createUser(UsersDto usersDto) {
		Users newUser = usersMapper.mapToUsers(usersDto, new Users());

		Optional<Users> optionalUser = userRepository.findUserByProviderId(newUser.getProviderId());
		if (optionalUser.isPresent()) {
			userRepository.updateLastLogin(OffsetDateTime.now(), optionalUser.get().getProviderId());
			log.info("user: {} logged in at {} ", OffsetDateTime.now(), optionalUser.get().getProviderId());

			Users existingUser = optionalUser.get();
			Authority authority = authorityRepository.findById(existingUser.getUserRoleId()).orElse(null);
			UsersDto registeredUserDto = usersMapper.mapToUsersDto(existingUser, authority);
			log.info("already registered: {} , authorities: {}", registeredUserDto, registeredUserDto.getAuthority().toString());

			return new UserOperationResult(registeredUserDto, false);
		}

		if (checkEmailDuplication(newUser.getEmail())) {
			throw new UserAlreadyRegisteredException(ErrorCode.EMAIL_ALREADY_EXISTS, newUser.getEmail(), newUser.getProvider());
		}

		//setting few fields or overriding.
		newUser.setName(Optional.ofNullable(usersDto.getName()).orElse(AuthConstants.ANONYMOUS_USER_NAME)); //setting the name if it passed null.
		newUser.setUserRoleId(RoleConstants.ONBOARDING_ID);

		Users savedUser = userRepository.save(newUser);

		Authority savedAuthority = authorityRepository.findById(savedUser.getUserRoleId()).orElse(null);
		log.info("first time saved user name:{}, role:{}, pId:{}", savedUser.getName(), savedAuthority, savedUser.getProviderId());
		UsersDto savedUserDto = usersMapper.mapToUsersDto(savedUser, savedAuthority);
		return new UserOperationResult(savedUserDto, true);
	}

	/**
	 * Fetch method for the user entity with all columns.
	 * Database exceptions (DataAccessException) are handled by GlobalExceptionHandler.
	 *
	 * @param providerId the unique ID of the user provided by a third-party provider
	 * @return UsersDto object, wrapped the {@linkplain Users} entity
	 * @throws UserNotFoundException if user with providerId is not found (404)
	 */
	//todo: to be tested.
	@Transactional(readOnly = true)
	@Override
	public UsersDto fetchUserByProviderId(String providerId) {
		Users users = userRepository.findById(providerId).orElseThrow(
				() -> new UserNotFoundException(ErrorCode.USER_NOT_FOUND, providerId)
		);
		Authority authority = authorityRepository.getReferenceById(users.getUserRoleId());
		return usersMapper.mapToUsersDto(users, authority);
	}

	@Override
	public Users fetchUserEntityByProviderId(String providerId) {
		return userRepository.findById(providerId).orElseThrow(
				() -> new UserNotFoundException(ErrorCode.USER_NOT_FOUND, providerId)
		);
	}

	@Override
	public boolean checkUserExists(String providerId) {
		return userRepository.existsById(providerId);
	}

	@Transactional(readOnly = true)
	public List<ResponseUserPreviewProfile> fetchUsersByProviderIdToPreview(List<String> providerIdList) {
		List<Users> users = userRepository.findAllById(providerIdList);
		return users.stream().map(usersMapper::mapToFriendListUserProfile)
				.toList();
	}

	@Transactional(readOnly = true)
	public ResponseUserPreviewProfile fetchUserByProviderIdToPreview(String providerId) {
		Users users = userRepository.findById(providerId).get();
		return usersMapper.mapToFriendListUserProfile(users);
	}


	@Override
	@Transactional(readOnly = true)
	public Users fetchUserEntityWithDetails(String providerId) {
		return userRepository.findUserWithDetailsByProviderId(providerId).orElseThrow(
				() -> new UserNotFoundException(ErrorCode.USER_NOT_FOUND, providerId)
		);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Users> fetchUsersWithDetailsBatch(List<String> providerIds) {
		if (providerIds == null || providerIds.isEmpty()) {
			return Map.of();
		}
		List<Users> users = userRepository.findUsersWithDetailsByProviderIds(providerIds);
		return users.stream()
				.collect(java.util.stream.Collectors.toMap(Users::getProviderId, user -> user));
	}

	/**
	 * Fetch method for the user entity with <b>selected</b> columns for REST API.
	 * Database exceptions (DataAccessException) are handled by GlobalExceptionHandler.
	 *
	 * @param providerId the unique ID of the user provided by a third-party provider
	 * @return PublicUserDto object, wrapped the {@linkplain Users} entity
	 * @throws UserNotFoundException if user with providerId is not found (404)
	 */
	@Transactional(readOnly = true)
	public PublicUserDto fetchPublicUserDetails(String providerId) {
		Users users = userRepository.findUserByProviderId(providerId).orElseThrow(
				() -> new UserNotFoundException(ErrorCode.USER_NOT_FOUND, providerId)
		);
		return usersMapper.mapToPublicUserDto(users);
	}


	/**
	 * Updating the user's data and role for Onboarding only. {@code name}, {@code username}, {@code country}, {@code dateOfBirth}
	 * can be updated.
	 * <p>
	 * This method is for onboarding data. User shouldn't update the username other than this step.
	 * Database exceptions (DataAccessException, DataIntegrityViolationException) are handled by GlobalExceptionHandler.
	 *
	 * @param onboardRequest an {@link OnboardRequest} object containing the updated user details
	 * @param providerId the unique ID of the user provided by a third-party provider
	 * @return boolean if it's processed or not.
	 * @throws OnboardException if the update fails (no rows affected)
	 */
	@Override
	@Transactional
	public boolean processOnboardingUpdate(OnboardRequest onboardRequest, String providerId) {
		String name = onboardRequest.name(); //name cannot be empty string or whitespace.
		if (name != null) {
			name = name.trim();
			if (name.isEmpty()) {
				name = null;
			}
		}

		int updatedRow = userRepository.updateOnboardingDetails(
				name,
				onboardRequest.username(),
				onboardRequest.country(),
				onboardRequest.gender(),
				onboardRequest.dateOfBirth(),
				providerId
		);

		int updatedRoleRows = updateUserRole(RoleConstants.USER_ID, providerId);

		if (updatedRow <= 0 || updatedRoleRows <= 0) {
			throw new OnboardException(ErrorCode.ONBOARDING_FAILED);
		}

		return true;
	}

	@Transactional
	public EditUserDetailsDto editUserDetails(EditUserDetailsDto userDetailsDto, String providerId){
		String instagramUsername = userDetailsDto.socialsDto() != null
				? userDetailsDto.socialsDto().instagramUsername()
				: null;
		String tiktokUsername = userDetailsDto.socialsDto() != null
				? userDetailsDto.socialsDto().tiktokUsername()
				: null;

		Integer updatedRows = userRepository.updateUserDetails(
				userDetailsDto.name(),
				userDetailsDto.country(),
				userDetailsDto.dateOfBirth(),
				providerId,
				instagramUsername,
				tiktokUsername,
				userDetailsDto.aboutMe()
		);

		if (updatedRows == 0) {
			throw new UserNotFoundException(ErrorCode.USER_NOT_FOUND, providerId);
		}

		return usersMapper.mapToEditUserDetailsDto(userDetailsDto);
	}

	@Transactional
	public SocialsDto createSocials(String providerId, SocialsDto dto) {
		Users entity = userRepository.getReferenceById(providerId);
		entity.setInstagramUsername(dto.instagramUsername());
		entity.setTiktokUsername(dto.tiktokUsername());

		try {
			userRepository.save(entity);
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.USER_SOCIALS_UPDATE_FAILED);
		}

		return new SocialsDto(entity.getInstagramUsername(), entity.getTiktokUsername());
	}

	@Transactional
	public SocialsDto updateSocials(String providerId, SocialsDto dto) {
		return userRepository.updateSocials(providerId, dto.instagramUsername(), dto.tiktokUsername());
	}

	public SocialsDto getSocials(String providerId) {
		return userRepository.findSocialsByProviderId(providerId);
	}

	@Transactional
	public SocialsDto deleteSocialsSelectively(String providerId, SocialsDto dto) {
		Users entity = userRepository.getReferenceById(providerId);

		if (dto.instagramUsername() == null) {
			entity.setInstagramUsername(null);
		}
		if (dto.tiktokUsername() == null) {
			entity.setTiktokUsername(null);
		}

		try {
			userRepository.save(entity);
		} catch (Exception e) {
				throw new GeneralException(ErrorCode.USER_SOCIALS_DELETE_FAILED);
		}
		return new SocialsDto(entity.getInstagramUsername(), entity.getTiktokUsername());
	}

	/**
	 * Validate if the user with provider's id and role exists.
	 * Database exceptions (DataAccessException) are handled by GlobalExceptionHandler.
	 *
	 * @param providerId the unique ID of the user
	 * @param roleName the name of the role to validate
	 * @return true if a user exists with id and role name. False if it's not exists with either role or id.
	 */
	@Override
	public boolean validateProviderIdAndRoleName(String providerId, String roleName) {
		return userRepository.existsUsersByProviderIdAndUserRole_RoleName(providerId, roleName.toUpperCase());
	}

	/**
	 * Deleting the user's data.
	 * Database exceptions (DataAccessException, DataIntegrityViolationException) are handled by GlobalExceptionHandler.
	 *
	 * @param providerId the unique ID of the user to be deleted
	 * @return if successfully deleted or not.
	 * @throws UserNotFoundException if user with providerId is not found (404)
	 */
	@Override
	@Transactional
	public boolean deleteUser(String providerId) {
		Users users = userRepository.findUserByProviderId(providerId).orElseThrow(
				() -> new UserNotFoundException(ErrorCode.USER_NOT_FOUND, providerId)
		);
		// If foreign key constraints fail, DataIntegrityViolationException will be caught by GlobalExceptionHandler
		userRepository.delete(users);
		return true;
	}

	/**
	 * A query method to update the role of the user with given id.
	 * Database exceptions (DataAccessException) are handled by GlobalExceptionHandler.
	 *
	 * @param roleId the ID of the new role to assign to the user
	 * @param providerId the unique ID of the user whose role is to be updated
	 * @return updated row count
	 */
	@Transactional
	public int updateUserRole(Integer roleId, String providerId) {
		return userRepository.updateUserRole(roleId, providerId);
	}

	/**
	 * Checks the DB, if the passed email exists.
	 * Database exceptions (DataAccessException) are handled by GlobalExceptionHandler.
	 *
	 * @param email of the registered user.
	 * @return true if the email already exists in DB.
	 */
	private boolean checkEmailDuplication(String email) {
		// No try-catch needed - DataAccessException will be caught by GlobalExceptionHandler
		return userRepository.existsUsersByEmail(email);
	}

	/**
	 * Fetches the avatar URL for a user.
	 * Database exceptions (DataAccessException) are handled by GlobalExceptionHandler.
	 *
	 * @param providerId the unique ID of the user
	 * @return the avatar URL of the user
	 * @throws ResourceNotFoundException if the user or avatar URL is not found (404)
	 */
	public String findUserAvatarUrl(String providerId){
		return userRepository.findAvatarUrlByProviderId(providerId);
	}

	@Override
	@Transactional
	public void deleteUserAvatarUrl(String providerId) {
		Integer rowsAffected = userRepository.deleteAvatarUrlByProviderId(providerId);
		if(rowsAffected == null || rowsAffected <= 0){
			throw new GeneralException(ErrorCode.USER_AVATAR_DELETE_FAILED);
		}
	}

	/**
	 * Updates the avatar URL for a user.
	 * Database exceptions (DataAccessException) are handled by GlobalExceptionHandler.
	 *
	 * @param providerId the unique ID of the user
	 * @param url the new avatar URL to set
	 * @return true if the avatar URL was successfully updated, false otherwise
	 */
	@Transactional
	public boolean saveUserAvatarUrl(String providerId, String url){
		Integer rowsAffected = userRepository.saveAvatarUrl(providerId, url);
		return rowsAffected != null && rowsAffected > 0;
	}
}

