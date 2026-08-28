package com.tripapp.backend.social.friendship;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FriendshipRepository extends JpaRepository<Friendship, FriendshipId> {

	@Query("SELECT f FROM Friendship f WHERE " +
			"(f.id.sentUser = :userId1 AND f.id.receivedUser = :userId2) OR " +
			"(f.id.sentUser = :userId2 AND f.id.receivedUser = :userId1) " +
			"ORDER BY f.updatedAt DESC LIMIT 1")
	Optional<Friendship> findLatestRelationship(@Param("userId1") String userId1,
	                                            @Param("userId2") String userId2);

	@Query("SELECT f FROM Friendship f WHERE " +
			"(f.id.sentUser = :userId1 AND f.id.receivedUser = :userId2) OR " +
			"(f.id.sentUser = :userId2 AND f.id.receivedUser = :userId1)")
	List<Friendship> findAllRelationshipsBetweenTwo(@Param("userId1") String userId1,
	                                      @Param("userId2") String userId2);

	@Modifying
	@Query("DELETE FROM Friendship f WHERE " +
			"(f.id.sentUser = :userId1 AND f.id.receivedUser = :userId2) OR " +
			"(f.id.sentUser = :userId2 AND f.id.receivedUser = :userId1)")
	void deleteByUserIds(@Param("userId1") String userId1,
	                     @Param("userId2") String userId2);

	@Query("SELECT f FROM Friendship f WHERE " +
			"(f.id.sentUser = :currentUserId AND f.id.receivedUser IN :candidateIds) OR " +
			"(f.id.receivedUser = :currentUserId AND f.id.sentUser IN :candidateIds)")
	List<Friendship> findRelationshipsBatch(@Param("currentUserId") String currentUserId,
	                                        @Param("candidateIds") List<String> candidateIds);


	@Query("SELECT f FROM Friendship f WHERE " +
			"(f.sentUser.providerId = :userId OR f.receivedUser.providerId = :userId) " +
			"AND f.status = com.tripapp.backend.social.friendship.FriendshipStatus.ACCEPTED")
	List<Friendship> getFriendsList(@Param("userId") String userId);

	@Query("SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END " +
			"FROM Friendship f WHERE f.id.sentUser = :userId1 AND f.id.receivedUser = :userId2 " +
			"AND f.status = com.tripapp.backend.social.friendship.FriendshipStatus.BLOCKED")
	boolean isBlockedBy(@Param("userId1") String blockerId, @Param("userId2") String blockedId);

}