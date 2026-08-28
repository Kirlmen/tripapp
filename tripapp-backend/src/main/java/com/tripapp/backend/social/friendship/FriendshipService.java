package com.tripapp.backend.social.friendship;

import com.tripapp.backend.shared.constants.AppConstants;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.users.ResponseUserPreviewProfile;
import com.tripapp.backend.users.UserService;
import com.tripapp.backend.users.Users;
import com.tripapp.backend.users.UsersMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FriendshipService {
	private final FriendshipRepository friendshipRepository;
	private final UserService userService;
	private final UsersMapper usersMapper;
	private final EntityManager em;
	private final CacheManager cacheManager;

	/**
	 * Checks if either user has blocked the other.
	 *
	 * @param userId1 First user's provider ID
	 * @param userId2 Second user's provider ID
	 * @return true if any active relationship has BLOCKED status, false otherwise
	 */
	public boolean isFriendBlocked(String userId1, String userId2) {
		Optional<Friendship> friendship = friendshipRepository.findLatestRelationship(userId1, userId2);
		return friendship.map(f -> f.getStatus() == FriendshipStatus.BLOCKED)
				.orElse(false);
	}

	/**
	 * Sends a friend request from sender to receiver.
	 * <p>
	 * Implements ONE relationship per user pair logic:
	 * <p>
	 * - If reciprocal PENDING exists (B→A when A sends to B), both become friends immediately
	 * <p>
	 * - If relationship exists, updates it based on current status
	 * <p>
	 * - If blocked by receiver, throws exception
	 *
	 * @param senderId Provider ID of user sending the request
	 * @param receiverId Provider ID of user receiving the request
	 * @throws GeneralException if users are same, receiver blocked sender, or already friends
	 */
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#senderId"),
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#receiverId")
	})
	public void sendFriendRequest(String senderId, String receiverId) {
		if (Objects.equals(senderId, receiverId)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_SELF_REQUEST);
		}

		if (friendshipRepository.isBlockedBy(receiverId, senderId)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_BLOCKED_BY_USER);
		}

		Optional<Friendship> senderToReceiver = friendshipRepository.findById(new FriendshipId(senderId, receiverId));
		Optional<Friendship> receiverToSender = friendshipRepository.findById(new FriendshipId(receiverId, senderId));

		//check both want to be friends (reciprocal pending) = auto-accept
		if (receiverToSender.isPresent() && receiverToSender.get().getStatus() == FriendshipStatus.PENDING) {
			Friendship reciprocal = receiverToSender.get();
			reciprocal.setStatus(FriendshipStatus.ACCEPTED);
			friendshipRepository.save(reciprocal);

			//delete opposite-direction record to keep only one ACCEPTED relationship
			senderToReceiver.ifPresent(friendshipRepository::delete);
			return;
		}

		//update or create. sender -> receiver relationship
		Friendship friendship;
		if (senderToReceiver.isPresent()) {
			friendship = senderToReceiver.get();
			FriendshipStatus currentStatus = friendship.getStatus();

			if (currentStatus == FriendshipStatus.ACCEPTED) {
				throw new GeneralException(ErrorCode.FRIENDSHIP_ALREADY_EXISTS);
			}
			if (currentStatus == FriendshipStatus.PENDING) {
				throw new GeneralException(ErrorCode.FRIENDSHIP_ALREADY_PENDING);
			}

			friendship.setStatus(FriendshipStatus.PENDING);
		} else {
			friendship = Friendship.of(
					em.getReference(Users.class, senderId),
					em.getReference(Users.class, receiverId),
					FriendshipStatus.PENDING
			);
		}

		friendshipRepository.save(friendship);
	}

	/**
	 * Accepts a friendship request from sender.
	 * Only the receiver can accept. Sender must have sent a PENDING request.
	 * <p>
	 * <b>Manually updates both users' cached friend lists for performance.</b>
	 *
	 * @param senderId   Provider ID of the user who sent the request
	 * @param receiverId Provider ID of the user accepting (must be logged-in user)
	 * @throws GeneralException if no PENDING request exists or request is from wrong direction
	 */
	@Transactional
	public void acceptFriendship(String senderId, String receiverId) {
		if (Objects.equals(senderId, receiverId)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_SELF_REQUEST);
		}

		Friendship friendship = friendshipRepository.findById(new FriendshipId(senderId, receiverId))
				.orElseThrow(() -> new GeneralException(ErrorCode.FRIENDSHIP_NO_PENDING_REQUEST));

		if (friendship.getStatus() != FriendshipStatus.PENDING) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_CANNOT_ACCEPT);
		}
		friendship.setStatus(FriendshipStatus.ACCEPTED);
		friendshipRepository.save(friendship);

		//clean up any opposite-direction record to avoid confusion in getLatestFriendshipStatus()
		friendshipRepository.findById(new FriendshipId(receiverId, senderId))
				.ifPresent(friendshipRepository::delete);

		//manually update cached friend lists
		Users sender = friendship.getSentUser();
		Users receiver = friendship.getReceivedUser();

		ResponseUserPreviewProfile senderProfile = usersMapper.mapToFriendListUserProfile(sender);
		ResponseUserPreviewProfile receiverProfile = usersMapper.mapToFriendListUserProfile(receiver);

		updateFriendListCache(sender.getProviderId(), receiverProfile);
		updateFriendListCache(receiver.getProviderId(), senderProfile);

	}

	/**
	 * Rejects a friendship request from sender.
	 * Sets status to REJECTED (soft delete) for matching algorithm history.
	 *
	 * @param senderId Provider ID of user who sent the request
	 * @param receiverId Provider ID of user rejecting (must be logged-in user)
	 * @throws GeneralException if no PENDING request exists
	 */
	//todo: on soft delete, eliminate this deleted friend from the other user's matching list.
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#senderId"),
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#receiverId")
	})
	public void rejectFriendship(String senderId, String receiverId) {
		if (Objects.equals(senderId, receiverId)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_SELF_REQUEST);
		}

		Friendship friendship = friendshipRepository.findById(new FriendshipId(senderId, receiverId))
				.orElseThrow(() -> new GeneralException(ErrorCode.FRIENDSHIP_NO_PENDING_REQUEST));

		if (friendship.getStatus() != FriendshipStatus.PENDING) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_CANNOT_REJECT);
		}

		//todo: add a cooldown maybe? after 30 days, delete rejected record?
		friendship.setStatus(FriendshipStatus.REJECTED);
		friendshipRepository.save(friendship);

		//clean up opposite-direction record to avoid confusion in getLatestFriendshipStatus()
		friendshipRepository.findById(new FriendshipId(receiverId, senderId))
				.ifPresent(friendshipRepository::delete);
	}

	/**
	 * Unfriends a user (removes ACCEPTED friendship).
	 * Sets status to DELETED (soft delete) to prevent re-matching for a while.
	 *
	 * @param userId1 Provider ID of first user
	 * @param userId2 Provider ID of second user
	 * @throws GeneralException if users are not currently friends
	 */
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#userId1"),
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#userId2")
	})
	public void unfriend(String userId1, String userId2) {
		if (Objects.equals(userId1, userId2)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_SELF_REQUEST);
		}

		Optional<Friendship> friendship1 = friendshipRepository.findById(new FriendshipId(userId1, userId2));
		Optional<Friendship> friendship2 = friendshipRepository.findById(new FriendshipId(userId2, userId1));

		//ignore the warning.
		Friendship activeFriendship = null;
		Friendship oppositeRecord = null;

		if (friendship1.isPresent() && friendship1.get().getStatus() == FriendshipStatus.ACCEPTED) {
			activeFriendship = friendship1.get();
			oppositeRecord = friendship2.orElse(null);
		} else if (friendship2.isPresent() && friendship2.get().getStatus() == FriendshipStatus.ACCEPTED) {
			activeFriendship = friendship2.get();
			oppositeRecord = friendship1.orElse(null);
		}

		if (activeFriendship == null) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_NOT_FRIENDS);
		}

		activeFriendship.setStatus(FriendshipStatus.DELETED);
		friendshipRepository.save(activeFriendship);

		//flush the save operation first to ensure consistency
		friendshipRepository.flush();

		if (oppositeRecord != null) {
			if (!em.contains(oppositeRecord)) {
				oppositeRecord = em.merge(oppositeRecord);
			}
			friendshipRepository.delete(oppositeRecord);
		}
	}

	/**
	 * Blocks a user. Prevents all future interactions.
	 * Creates or updates relationship to BLOCKED status.
	 *
	 * @param blockerId Provider ID of user doing the blocking
	 * @param blockedId Provider ID of user being blocked
	 * @throws GeneralException if trying to block yourself
	 */
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#blockerId"),
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#blockedId")
	})
	public void blockUser(String blockerId, String blockedId) {
		if (Objects.equals(blockerId, blockedId)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_SELF_REQUEST);
		}

		Friendship friendship = friendshipRepository.findById(new FriendshipId(blockerId, blockedId))
				.orElse(Friendship.of(
						em.getReference(Users.class, blockerId),
						em.getReference(Users.class, blockedId),
						FriendshipStatus.BLOCKED
				));

		friendship.setStatus(FriendshipStatus.BLOCKED);
		friendshipRepository.save(friendship);

		//cleaning any left over relation record, doesn't matter after blocking.
		friendshipRepository.findById(new FriendshipId(blockedId, blockerId))
				.ifPresent(friendshipRepository::delete);
	}

	/**
	 * Unblocks a user. Removes the block by deleting the BLOCKED relationship.
	 * <p>
	 * Users return to neutral state (no relationship).
	 *
	 * @param blockerId Provider ID of user who blocked
	 * @param blockedId Provider ID of user who was blocked
	 * @throws GeneralException if no BLOCKED relationship exists
	 */
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#blockerId"),
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#blockedId")
	})
	public void unblockUser(String blockerId, String blockedId) {
		if (Objects.equals(blockerId, blockedId)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_SELF_REQUEST);
		}

		Optional<Friendship> friendshipOpt = friendshipRepository.findById(new FriendshipId(blockerId, blockedId));

		//if no record exists, user hasn't blocked this person
		if (friendshipOpt.isEmpty()) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_NOT_BLOCKED);
		}

		Friendship friendship = friendshipOpt.get();

		//if record exists but status is not BLOCKED, user hasn't blocked this person
		if (friendship.getStatus() != FriendshipStatus.BLOCKED) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_NOT_BLOCKED);
		}

		//hard delete. Users return to neutral state
		friendshipRepository.delete(friendship);
	}

	/**
	 * Updates a user's friend list cache by appending a new friend.
	 * <p>
	 * If cache doesn't exist, it does nothing (will be loaded on next request).
	 *
	 * @param userId The user whose cache should be updated
	 * @param newFriend The new friend to append to the cached list
	 */
	private void updateFriendListCache(String userId, ResponseUserPreviewProfile newFriend) {
		Cache cache = cacheManager.getCache(AppConstants.FRIENDSLIST_CACHE_NAME);
		if (cache != null) {
			Cache.ValueWrapper wrapper = cache.get(userId);
			if (wrapper != null && wrapper.get() != null) {
				@SuppressWarnings("unchecked")
				List<ResponseUserPreviewProfile> existingList = (List<ResponseUserPreviewProfile>) wrapper.get();
				if (existingList != null) {
					List<ResponseUserPreviewProfile> updatedList = new ArrayList<>(existingList);
					updatedList.add(newFriend);
					cache.put(userId, updatedList);
				}
			}
			// If cache entry doesn't exist, do nothing - it will be loaded lazily on next getFriendsList call
		}
	}

	/**
	 * Cancels a PENDING friend request that the user sent.
	 * Deletes the request (hard delete - no history needed for cancelled requests).
	 *
	 * @param senderId Provider ID of user who sent the request (must be logged-in user)
	 * @param receiverId Provider ID of user who received the request
	 * @throws GeneralException if no PENDING request exists
	 */
	@Transactional
	@Caching(evict = {
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#senderId"),
			@CacheEvict(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#receiverId")
	})
	public void cancelFriendRequest(String senderId, String receiverId) {
		if (Objects.equals(senderId, receiverId)) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_SELF_REQUEST);
		}

		Friendship friendship = friendshipRepository.findById(new FriendshipId(senderId, receiverId))
				.orElseThrow(() -> new GeneralException(ErrorCode.FRIENDSHIP_NO_PENDING_REQUEST));

		if (friendship.getStatus() != FriendshipStatus.PENDING) {
			throw new GeneralException(ErrorCode.FRIENDSHIP_CANNOT_CANCEL);
		}

		//hard delete. Canceled requests don't need history
		friendshipRepository.delete(friendship);
	}

	public Optional<Friendship> getLatestFriendshipStatus(String user1, String user2) {
		return friendshipRepository.findLatestRelationship(user1, user2);
	}

	/*mainly created for fetching the users at the candidate list in matched algorithm to eliminate deleted, rejected
	* and blocked users from the user's matched list.
	 */
	public List<Friendship> getFriendshipsInBatch(String currentUserId, List<String> candidateUserIds){
		return friendshipRepository.findRelationshipsBatch(currentUserId, candidateUserIds);
	}

	@Cacheable(value = AppConstants.FRIENDSLIST_CACHE_NAME, key = "#providerId")
	public List<ResponseUserPreviewProfile> getFriendsList(String providerId) {
		List<String> userIdList = friendshipRepository.getFriendsList(providerId).stream()
				.filter(e -> e.getStatus() == FriendshipStatus.ACCEPTED) //safeguard.
				.map(e -> {
					if (Objects.equals(e.getId().getSentUser(), providerId)) {
						return e.getReceivedUser().getProviderId();
					} else {
						return e.getSentUser().getProviderId();
					}
				})
				.toList();

		return userService.fetchUsersByProviderIdToPreview(userIdList);
	}

}
