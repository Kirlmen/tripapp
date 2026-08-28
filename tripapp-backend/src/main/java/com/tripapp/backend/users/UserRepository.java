package com.tripapp.backend.users;

import com.tripapp.backend.auth.OnboardRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for querying {@linkplain Users} entity.
 *
 * @author Volkan Bayrak
 * @see Users
 * @see UserService
 */
@Repository
interface UserRepository extends JpaRepository<Users, String> {

	String USER_ROLE_ID = "userRoleId";
	String PROVIDER_ID = "providerId";
	String DATE_OF_BIRTH = "dateOfBirth";
	String GENDER = "gender";
	String COUNTRY = "country";
	String USERNAME = "username";

	/**
	 * Finds a user by their unique provider ID.
	 *
	 * @param providerId The unique ID of the user provided by a third-party provider.
	 * @return An {@link Optional} containing the user if found, or empty if not.
	 */
	Optional<Users> findUserByProviderId(String providerId);

	@Query("SELECT DISTINCT u FROM Users u " +
			"left join fetch u.userTravelerStyles uts " +
			"left join fetch uts.travelerStyle " +
			"left join fetch u.userKnownLanguages " +
			"left join fetch u.userInterestAssignments uia " +
			"left join fetch uia.interest " +
			"left join fetch u.trips " +
			"left join fetch u.visitedCountries " +
			"where u.providerId = :providerId")
	Optional<Users> findUserWithDetailsByProviderId(String providerId);

	/**
	 * Fetches multiple users with ALL their relationships in optimized queries.
	 * Uses IN clause to fetch all users at once, then eagerly loads all related data.
	 * This prevents N+1 queries when loading multiple users.
	 *
	 * @param providerIds List of provider IDs to fetch
	 * @return List of Users with all relationships loaded
	 */
	@Query("SELECT DISTINCT u FROM Users u " +
			"left join fetch u.userTravelerStyles uts " +
			"left join fetch uts.travelerStyle " +
			"left join fetch u.userKnownLanguages " +
			"left join fetch u.userInterestAssignments uia " +
			"left join fetch uia.interest " +
			"where u.providerId IN :providerIds")
	List<Users> findUsersWithDetailsByProviderIds(@Param("providerIds") List<String> providerIds);

	/**
	 * Query for if user exists with given id and role name. Currently used for internal access token's claim validation.
	 * <p>
	 * Role in the access token might be outdated or malformed. But in the DB, it'll always be correct.
	 * </p>
	 *
	 * @param providerId unique id of the user by a given registered 3rd party provider.
	 * @param roleName   user's role name to validate.
	 * @return true if user exists with given id and role, false if it's not.
	 */
	@Query("select case when count(u) > 0 then true else false end from Users u join Authority a on u.userRoleId = a.id where u.providerId = :providerId and a.roleName = :roleName")
	boolean existsUsersByProviderIdAndUserRole_RoleName(@Param(PROVIDER_ID) String providerId, @Param("roleName") String roleName);


	/**
	 * User entity query used for updating the columns for {@linkplain OnboardRequest}. Onboarding will not finish if updating would fail.
	 * Note: Bulk JPQL updates bypass JPA auditing, so we manually set updated_at.
	 *
	 * @param name        user's real name. If it is null, the name will not be changed.
	 * @param username    unique username with letters and numbers.
	 * @param country     country of the user.
	 * @param gender      Male or Female should pass.
	 * @param dateOfBirth YYYY-MM-DD format. 18+ restriction.
	 * @param providerId  unique id of the user, given by the third party provider that user registered.
	 * @return updated row count
	 */
	@Modifying(clearAutomatically = true)
	@Query("update Users u set u.name = COALESCE(:name, u.name), u.username = :username, u.country = :country, u.gender = :gender, u.dateOfBirth = :dateOfBirth, u.updatedAt = CURRENT_TIMESTAMP where u.providerId = :providerId")
	Integer updateOnboardingDetails(@Param("name") String name,
	                                @Param(USERNAME) String username,
	                                @Param(COUNTRY) String country,
	                                @Param(GENDER) String gender,
	                                @Param(DATE_OF_BIRTH) LocalDate dateOfBirth,
	                                @Param(PROVIDER_ID) String providerId);

	@Modifying(clearAutomatically = true)
	@Query("update Users u set" +
			" u.name = COALESCE(:name, u.name), " +
			"u.country = COALESCE(:country, u.country)," +
			" u.dateOfBirth = COALESCE(:dateOfBirth, u.dateOfBirth)," +
			" u.instagramUsername = COALESCE(:instagramUsername, u.instagramUsername)," +
			" u.tiktokUsername = COALESCE(:tiktokUsername, u.tiktokUsername)," +
			" u.aboutMe = COALESCE(:aboutMe, u.aboutMe)," +
			" u.updatedAt = CURRENT_TIMESTAMP" +
			" where u.providerId = :providerId")
	Integer updateUserDetails(@Param("name") String name,
	                          @Param(COUNTRY) String country,
	                          @Param(DATE_OF_BIRTH) LocalDate dateOfBirth,
	                          @Param(PROVIDER_ID) String providerId,
	                          @Param("instagramUsername") String instagramUsername,
	                          @Param("tiktokUsername") String tiktokUsername,
	                          @Param("aboutMe") String aboutMe);

	/**
	 * Updates the role of a user based on their provider ID.
	 * Note: Bulk JPQL updates bypass JPA auditing, so we manually set updated_at.
	 *
	 * @param userRoleId The ID of the new role to assign to the user.
	 * @param providerId The unique ID of the user provided by a third-party provider.
	 * @return The number of rows affected by the update.
	 */
	@Modifying(clearAutomatically = true)
	@Query("update Users u set u.userRoleId = :userRoleId, u.updatedAt = CURRENT_TIMESTAMP where u.providerId = :providerId")
	Integer updateUserRole(@Param(USER_ROLE_ID) Integer userRoleId,
	                       @Param(PROVIDER_ID) String providerId);

	/**
	 * Checks if a user exists with the given email address.
	 *
	 * @param email The email address to check.
	 * @return {@code true} if a user exists with the given email, {@code false} otherwise.
	 */
	boolean existsUsersByEmail(String email);

	@Modifying(clearAutomatically = true)
	@Query("update Users u set u.lastLogin = :lastLogin, u.updatedAt = CURRENT_TIMESTAMP where u.providerId = :providerId")
	void updateLastLogin(@Param("lastLogin") OffsetDateTime lastLogin,
	                     @Param(PROVIDER_ID) String providerId);

	@Modifying(clearAutomatically = true)
	@Query("update Users u set u.avatarUrl = :avatarUrl, u.updatedAt = CURRENT_TIMESTAMP where u.providerId = :providerId")
	Integer saveAvatarUrl(@Param(PROVIDER_ID) String providerId,
	                      @Param("avatarUrl") String avatarUrl);

	@Modifying(clearAutomatically = true)
	@Query("update Users u set u.avatarUrl = null, u.updatedAt = CURRENT_TIMESTAMP where u.providerId = :providerId")
	Integer deleteAvatarUrlByProviderId(@Param(PROVIDER_ID) String providerId);

	@Query("select u.avatarUrl from Users u where u.providerId = :providerId")
	String findAvatarUrlByProviderId(@Param(PROVIDER_ID) String providerId);

	@Modifying(clearAutomatically = true)
	@Query("update Users u set" +
			" u.instagramUsername = COALESCE(:instagramUsername, u.instagramUsername)," +
			" u.tiktokUsername = COALESCE(:tiktokUsername, u.tiktokUsername)," +
			" u.updatedAt = CURRENT_TIMESTAMP" +
			" where u.providerId = :providerId")
	SocialsDto updateSocials(@Param(PROVIDER_ID) String providerId,
	                         @Param("instagramUsername") String instagramUsername,
	                         @Param("tiktokUsername") String tiktokUsername);

	@Query("select u.instagramUsername, u.tiktokUsername from Users u where u.providerId = :providerId")
	SocialsDto findSocialsByProviderId(@Param(PROVIDER_ID) String providerId);
}
