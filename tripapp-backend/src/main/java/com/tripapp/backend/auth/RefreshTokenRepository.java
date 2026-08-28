package com.tripapp.backend.auth;

import jakarta.validation.constraints.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for managing RefreshToken entities.
 * Extends JpaRepository to provide basic CRUD operations and custom queries.
 */
@Repository
interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

	/**
	 * JPQL method to find the refresh token by the hashed value that registered.
	 * @param tokenHash hashed token value as byte.
	 * @return Optional {@link RefreshToken} entity.
	 */
	Optional<RefreshToken> findRefreshTokenByTokenHash(@NotNull byte[] tokenHash);

	/**
	 * Before generating a new {@link RefreshToken} for the user, this query will invalidate the previous ones in the DB.
	 * This is a sanity-check method. Updating is already Invalidating the previous singular token.
	 * @param providerId of the User to revoke previous tokens.
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("update RefreshToken  r set r.isCurrent = false where r.providerId = :providerId")
	void invalidateAllRefreshTokensByProviderId(@Param("providerId") String providerId);

	/**
	 * Sliding the previous {@link RefreshToken} of the User, and replacing with the new one.
	 * @param isCurrent boolean holds the token is the latest one or not.
	 * @param replacedBy the new token's hash.
	 * @param uuid Refresh token's SQL id.
	 * @return {@code int}, updated row count
	 */
	@Query("update RefreshToken r set r.isCurrent = :isCurrent, r.replacedBy.id = :replacedBy where r.id = :uuid")
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	Integer setCurrentRefreshToken(@Param("isCurrent") Boolean isCurrent,
	                           @Param("replacedBy") UUID replacedBy,
	                           @Param("uuid") UUID uuid);



}

