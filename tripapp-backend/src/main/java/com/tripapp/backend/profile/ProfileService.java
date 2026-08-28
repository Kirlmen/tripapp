package com.tripapp.backend.profile;

import com.tripapp.backend.shared.constants.AppConstants;
import com.tripapp.backend.shared.exception.EntityDeleteException;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.shared.integration.r2bucket.R2Service;
import com.tripapp.backend.social.friendship.FriendshipService;
import com.tripapp.backend.trips.ResponseTrips;
import com.tripapp.backend.trips.TripsService;
import com.tripapp.backend.users.*;
import com.tripapp.backend.users.exceptions.UserNotFoundException;
import com.tripapp.backend.users.interests.ResponseUserInterest;
import com.tripapp.backend.users.interests.UserInterestService;
import com.tripapp.backend.users.styles.traveler.ResponseUserTravelerStyle;
import com.tripapp.backend.users.styles.traveler.TravelerStyleService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ProfileService {

	private final VisitedCountryRepository visitedRepository;
	private final VisitedCountryMapper mapper;
	private final UserService userService;
	private final TripsService tripsService;
	private final FriendshipService friendshipService;
	private final R2Service r2Service;
	private final UserKnownLanguagesService knownLanguagesService;
	private final TravelerStyleService travelerStyleService;
	private final UserInterestService interestService;
	private final UsersMapper usersMapper;


	/**
	 * Gets All the country codes belongs to the user.
	 * @param providerId Unique identifier of User.
	 * @return List of country codes saved in DB.
	 */
	public List<String> getAllCountryCodes(String providerId) {
		return visitedRepository.findCountryCodesByProviderId(providerId)
				.orElseThrow(() -> new UserNotFoundException(ErrorCode.USER_NOT_FOUND));
	}

	/**
	 * Persisting the data of providerID + CountryCodes to DB. Saves the list and Flush.
	 * @param providerId Unique identifier of User.
	 * @param countries Country codes passed by Frontend.
	 * @return A List of saved Country codes belongs to the User.
	 */
	//provider+country is unique for duplicate protection.
	@Transactional
	public ResponseVisitedCountriesList saveVisitedCountries(String providerId, List<RequestCountryCodes> countries) {
		List<VisitedCountry> entities = countries.stream()
				.map(e -> mapper.toEntity(e, providerId))
				.filter(Objects::nonNull)
				.toList();
		List<String> ccList = visitedRepository.saveAllAndFlush(entities).stream()
				.map(VisitedCountry::getCountryCode)
				.filter(Objects::nonNull)
				.toList();
		 return new ResponseVisitedCountriesList(ccList);
	}



	/**
	 * Delete all the Country codes from DB passed from frontend.
	 * @param providerId Unique identifier of User.
	 * @param countries Country codes passed by Frontend.
	 */
	@Transactional
	public void deleteVisitedCountries(String providerId, List<RequestCountryCodes> countries) {
		List<String> countryCodesList = countries.stream()
				.map(RequestCountryCodes::countryCode)
				.filter(Objects::nonNull)
				.toList();
		int deletedRows = visitedRepository.deleteByProviderIdAndCountryCodeIn(providerId, countryCodesList);
		if(deletedRows <= 0){
			throw new EntityDeleteException(ErrorCode.ENTITY_DELETE_FAILED, providerId, countryCodesList);
		}
	}

	/**
	 * Updates (replaces) all visited countries for a user.
	 * Performs a diff operation: removes countries not in the new list and adds new ones.
	 * If no existing countries found in DB, saves all provided countries.
	 *
	 * @param providerId Unique identifier of User
	 * @param countries List of country codes to set as the new complete list
	 * @return List of newly added country codes
	 */
	@Transactional
	protected ResponseVisitedCountriesList updateVisitedCountries(String providerId, List<RequestCountryCodes> countries) {
		List<String> dbCountryCodes = visitedRepository.findCountryCodesByProviderId(providerId)
				.orElse(List.of());

		// If db is empty, save all provided countries
		if (dbCountryCodes.isEmpty()) {
			return saveVisitedCountries(providerId, countries);
		}

		List<String> requestedCodes = countries.stream()
				.map(RequestCountryCodes::countryCode)
				.filter(Objects::nonNull)
				.toList();

		List<String> codesToDelete = dbCountryCodes.stream()
				.filter(code -> !requestedCodes.contains(code))
				.toList();

		List<VisitedCountry> entitiesToAdd = countries.stream()
				.filter(dto -> !dbCountryCodes.contains(dto.countryCode()))
				.map(dto -> mapper.toEntity(dto, providerId))
				.filter(Objects::nonNull)
				.toList();

		try {
			if (!codesToDelete.isEmpty()) {
				visitedRepository.deleteByProviderIdAndCountryCodeIn(providerId, codesToDelete);
			}
			List<String> addedCodes = visitedRepository.saveAllAndFlush(entitiesToAdd).stream()
					.map(VisitedCountry::getCountryCode)
					.filter(Objects::nonNull)
					.toList();

			return new ResponseVisitedCountriesList(addedCodes);
		} catch (Exception e) {
			throw new GeneralException(ErrorCode.VISITED_COUNTRIES_UPDATE_FAILED);
		}
	}

	/**
	 * Fetches complete profile data for the authenticated user (includes email).
	 * Used for viewing one's own profile.
	 *
	 * @param providerId Unique identifier of User.
	 * @return ResponseProfile with all user data including email
	 */
	@Cacheable(value = AppConstants.PROFILES_CACHE_NAME, key = "#root.methodName + ':' + #providerId")
	public ResponseProfile fetchProfileData(String providerId){
		Users user = userService.fetchUserEntityWithDetails(providerId);
		PublicUserDto userDto = usersMapper.mapToPublicUserDto(user);

		ProfileDataComponents components = extractProfileComponents(user, providerId);

		return new ResponseProfile(userDto, components.visitedCountryCodes, components.tripsList,
				components.avatarUrl, components.knownLanguages, components.travelerStyles, components.interestList);
	}

	/**
	 * Fetches public profile data for viewing other users' profiles (excludes email).
	 * Used when viewing profiles of other users from matching results or social features.
	 *
	 * @param searchedUserId Unique identifier of the user whose profile to fetch
	 * @param currentUserId Unique identifier of the current user who is looking up the 3rd person's profile.
	 * @return ResponsePublicProfile with public user data (no email)
	 */
	//todo: fetch relation, decide, and continue. we can add send msg button for only friends etc. fetch once.
	@Cacheable(value = AppConstants.PROFILES_CACHE_NAME, key = "#root.methodName + ':' + #searchedUserId")
	public ResponsePublicProfile fetchPublicProfileData(String currentUserId, String searchedUserId){
		if(friendshipService.isFriendBlocked(currentUserId, searchedUserId)){
			throw new GeneralException(ErrorCode.PROFILE_BLOCKED_RELATIONSHIP);
		}
		Users user = userService.fetchUserEntityWithDetails(searchedUserId);
		ResponsePublicUserDto userDto = usersMapper.mapToResponsePublicUserDto(user);

		ProfileDataComponents components = extractProfileComponents(user, searchedUserId);

		return new ResponsePublicProfile(userDto, components.visitedCountryCodes, components.tripsList,
				components.avatarUrl, components.knownLanguages, components.travelerStyles, components.interestList);
	}

	/**
	 * Extracts common profile components from a loaded user entity.
	 * This method contains the shared logic between fetchProfileData and fetchPublicProfileData.
	 * All data is extracted from the already-loaded user entity - no additional queries!
	 *
	 * @param user Fully loaded Users entity with all relationships
	 * @param providerId User's provider ID (for fetching trip styles)
	 * @return ProfileDataComponents containing all extracted profile data
	 */
	private ProfileDataComponents extractProfileComponents(Users user, String providerId) {
		// Extract visited country
		List<String> visitedCountryCodes = user.getVisitedCountries().stream()
				.map(VisitedCountry::getCountryCode)
				.toList();

		String avatarUrl = user.getAvatarUrl() != null ? user.getAvatarUrl() : "";

		List<ResponseTrips> tripsList = tripsService.fetchTripsByProviderId(providerId);
		List<ResponseUserKnownLanguages> knownLanguages = user.getUserKnownLanguages().stream()
				.map(lang -> new ResponseUserKnownLanguages(lang.getId(), lang.getLanguages()))
				.toList();

		List<ResponseUserTravelerStyle> travelerStyles = user.getUserTravelerStyles().stream()
				.map(uts -> new ResponseUserTravelerStyle(
						user.getProviderId(),
						String.valueOf(uts.getTravelerStyle().getId())
				))
				.toList();

		List<ResponseUserInterest> interestList = user.getUserInterestAssignments().stream()
				.map(uia -> new ResponseUserInterest(
						user.getProviderId(),
						String.valueOf(uia.getInterest().getId())
				))
				.toList();

		return new ProfileDataComponents(visitedCountryCodes, tripsList, avatarUrl,
				knownLanguages, travelerStyles, interestList);
	}

	/**
	 * Internal record to hold extracted profile data components.
	 * Used to pass multiple values from extractProfileComponents() method.
	 */
	private record ProfileDataComponents(
			List<String> visitedCountryCodes,
			List<ResponseTrips> tripsList,
			String avatarUrl,
			List<ResponseUserKnownLanguages> knownLanguages,
			List<ResponseUserTravelerStyle> travelerStyles,
			List<ResponseUserInterest> interestList
	) {}




	/**
	 * Updates all profile data for a user including personal details, visited countries,
	 * known languages, and traveler styles.
	 * This is a PATCH operation - only non-null fields in the request will be updated.
	 * Returns only the updated fields, not the complete profile (efficient partial update).
	 * Evicts both profile cache variants to prevent stale data.
	 *
	 * @param dto RequestProfile containing profile fields to update (null fields are ignored)
	 * @param providerId Unique identifier of User
	 * @return ResponseProfile containing only the updated fields
	 */
	@Transactional
	@Modifying
	@Caching(evict = {
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchProfileData:' + #providerId"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchPublicProfileData:' + #providerId")
	})
	public ResponseEditProfile updateProfileData(RequestProfile dto, String providerId){
		EditUserDetailsDto editUserDetailsDto = null;
		List<String> visitedCountryCodes = null;
		List<ResponseUserKnownLanguages> knownLanguages = null;
		List<ResponseUserTravelerStyle> travelerStyle = null;
		List<ResponseUserInterest> interestList = null;

		// Update only non nulls that provided
		if (dto.usersDto() != null) {
			editUserDetailsDto = updateUserDetails(dto.usersDto(), providerId);
		}
		if (dto.countries() != null) {
			ResponseVisitedCountriesList updatedCountries = updateVisitedCountries(providerId, dto.countries());
			visitedCountryCodes = updatedCountries.countriesList();
		}
		if (dto.knownLanguages() != null) {
			knownLanguages = knownLanguagesService.updateUserKnownLanguages(dto.knownLanguages(), providerId);
		}
		if (dto.travelerStyles() != null) {
			travelerStyle = travelerStyleService.updateUserTravelerStyles(dto.travelerStyles(), providerId);
		}
		if (dto.userInterest() != null) {
			interestList = interestService.updateUserInterests(dto.userInterest(), providerId);
		}

		return new ResponseEditProfile(editUserDetailsDto, visitedCountryCodes, knownLanguages, travelerStyle, interestList);
	}


	/**
	 * Generates a presigned URL for uploading a user's avatar to R2 storage.
	 * Handles deletion of old avatar if exists before generating new presigned URL.
	 * This method orchestrates between R2Service (storage operations) and UserService (database operations).
	 * <p>
	 * Security: Filename is validated by @Pattern in PresignRequest DTO, and R2Service only extracts
	 * the file extension to construct a safe object key. The actual filename is not stored or returned.
	 *
	 * @param providerId the unique provider ID of the user
	 * @param filename the original filename with extension (validated and sanitized)
	 * @return a PresignedUploadResponse containing both the upload URL and the final public URL
	 */
	@Transactional
	public R2Service.PresignedUploadResponse generateAvatarUploadUrl(String providerId, String filename) {
		String existingAvatarUrl = userService.findUserAvatarUrl(providerId);
		if (existingAvatarUrl != null) {
			try {
				r2Service.deleteAvatar(existingAvatarUrl);
				userService.deleteUserAvatarUrl(providerId);
			} catch (Exception e) {
				throw new RuntimeException("Failed to delete old avatar", e);
			}
		}

		return r2Service.generatePresignedUrl(providerId, filename);
	}

	/**
	 * Retrieves the public avatar URL for a user from the database.
	 *
	 * @param providerId the unique provider ID of the user
	 * @return the public URL of the user's avatar, or null if not found
	 */
	public String getAvatarUrl(String providerId) {
		return userService.findUserAvatarUrl(providerId);
	}

	/**
	 * Confirms that the avatar was uploaded to R2 and saves the public URL to the database.
	 * This method orchestrates verification (R2Service) and persistence (UserService).
	 *
	 * @param providerId the unique provider ID of the user
	 * @param publicUrl the public URL to verify and save
	 * @throws IllegalArgumentException if the URL format is invalid or the file doesn't exist in R2
	 */
	@Caching(evict = {
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchProfileData:' + #providerId"),
			@CacheEvict(value = AppConstants.PROFILES_CACHE_NAME, key = "'fetchPublicProfileData:' + #providerId")
	})
	@Transactional
	public void confirmAndSavePublicAvatarUrl(String providerId, String publicUrl) {
		boolean check = r2Service.verifyAvatarExists(providerId, publicUrl);
		if(!check){
			throw new GeneralException(ErrorCode.AVATAR_NOT_FOUND);
		}
		userService.saveUserAvatarUrl(providerId, publicUrl);
	}

	/**
	 * Updates user details such as name, country, and date of birth.
	 *
	 * @param dto EditUserDetailsDto containing fields to update
	 * @param providerId Unique identifier of User
	 * @return Updated user details as PublicUserDto
	 */
	public EditUserDetailsDto updateUserDetails(EditUserDetailsDto dto, String providerId){
		return userService.editUserDetails(dto, providerId);
	}

	/**
	 * Retrieves all known languages for a user.
	 *
	 * @param providerId Unique identifier of User
	 * @return List of user's known languages as DTOs
	 */
	public List<ResponseUserKnownLanguages> getKnownLanguages(String providerId){
		return knownLanguagesService.getUserKnownLanguages(providerId);
	}

	/**
	 * Saves new known languages for a user.
	 *
	 * @param dto RequestUserKnownLanguages containing list of language names to add
	 * @param providerId Unique identifier of User
	 * @return List of newly saved languages as DTOs
	 */
	public List<ResponseUserKnownLanguages> saveKnownLanguages(RequestUserKnownLanguages dto, String providerId){
		return knownLanguagesService.saveUserKnownLanguages(dto, providerId);
	}

	/**
	 * Deletes specific known languages for a user.
	 *
	 * @param dto RequestUserKnownLanguages containing list of language names to remove
	 * @param providerId Unique identifier of User
	 */
	public void deleteKnownLanguages(RequestUserKnownLanguages dto, String providerId){
		knownLanguagesService.deleteUserKnownLanguages(dto, providerId);
	}

	/**
	 * Updates (replaces) all known languages for a user.
	 * Performs a diff operation: removes languages not in the new list and adds new ones.
	 *
	 * @param dto RequestUserKnownLanguages containing the new complete list of languages
	 * @param providerId Unique identifier of User
	 * @return List of newly added languages as DTOs
	 */
	public List<ResponseUserKnownLanguages> updateKnownLanguages(RequestUserKnownLanguages dto, String providerId){
		return knownLanguagesService.updateUserKnownLanguages(dto, providerId);
	}
}
