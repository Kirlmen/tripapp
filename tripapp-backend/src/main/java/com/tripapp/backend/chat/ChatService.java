package com.tripapp.backend.chat;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.shared.util.TripappUtility;
import com.tripapp.backend.users.ResponseUserPreviewProfile;
import com.tripapp.backend.users.UserService;
import com.tripapp.backend.users.Users;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service class for managing chat functionality including chatrooms and messages.
 * <p>
 * This service handles:
 * <ul>
 * <li>User presence tracking (online/offline status) via cache</li>
 * <li>Real-time presence broadcasting to chatroom participants</li>
 * <li>Message sending with NSFW filtering</li>
 * <li>Chatroom creation and retrieval with race condition handling</li>
 * </ul>
 * <p>
 * <strong>Chatroom Model:</strong> Chatrooms are created between exactly two users.
 * User IDs are normalized (sorted) to ensure (userA, userB) and (userB, userA)
 * always map to the same chatroom.
 * <p>
 * <strong>Presence System:</strong> User connection status is tracked in cache
 * and broadcast to all chatrooms the user participates in.
 *
 * @author Volkan Bayrak
 * @see ChatController
 * @see NsfwFilter
 */
@Service
@Slf4j
public class ChatService {
	private final ChatroomRepository chatroomRepository;
	private final ChatroomUserMetadataRepository metadataRepository;
	private final UserService userService;
	private final NsfwFilter nsfwFilter;
	private final EntityManager em;
	private final ChatMessageRepository chatMessageRepository;
	private final SimpMessagingTemplate messagingTemplate;

	public ChatService(ChatroomRepository chatroomRepository,
	                   ChatroomUserMetadataRepository metadataRepository,
	                   UserService userService,
	                   NsfwFilter nsfwFilter,
	                   EntityManager em,
	                   ChatMessageRepository chatMessageRepository,
	                   SimpMessagingTemplate messagingTemplate) {
		this.chatroomRepository = chatroomRepository;
		this.metadataRepository = metadataRepository;
		this.userService = userService;
		this.nsfwFilter = nsfwFilter;
		this.em = em;
		this.chatMessageRepository = chatMessageRepository;
		this.messagingTemplate = messagingTemplate;
	}


	/**
	 * Broadcasts presence update to all chatrooms where the user is a participant.
	 * Only users who have subscribed to /topic/chatroom.{id}/presence will receive this.
	 */
	public void broadcastChatPresenceUpdate(String providerId, UserChatStatus status) {
		List<Chatroom> chatrooms = chatroomRepository.findAllByParticipant(providerId);

		if (chatrooms.isEmpty()) {
			return;
		}

		PresenceUpdateDto update = new PresenceUpdateDto(providerId, status);

		for (Chatroom chatroom : chatrooms) {
			String destination = "/topic/chatroom." + chatroom.getId() + "/presence";
			messagingTemplate.convertAndSend(destination, update);
		}

		log.debug("Broadcast {} for user {} to {} chatroom(s)", status, providerId, chatrooms.size());
	}

	/**
	 * Retrieves the provider ID of the other participant in a chatroom.
	 * Used by WebSocket event listener to handle presence subscriptions.
	 */
	@Transactional(readOnly = true)
	public String getPartnerId(UUID chatroomId, String currentUserId) {
		return chatroomRepository.findById(chatroomId)
				.map(chatroom -> chatroom.findOtherUser(currentUserId).getProviderId())
				.orElse(null);
	}

//  /**
//   * Checks the current online/offline status of a user.
//   * <p>
//   * Returns the cached status or {@link UserChatStatus#OFFLINE} if not found in cache.
//   *
//   * @param providerId The unique provider ID of the user to check
//   * @return The user's current chat status (ONLINE or OFFLINE)
//   */
//  public UserChatStatus checkUserStatus(String providerId) {
//     UserChatStatus result = connectionStatusCache.get(providerId, UserChatStatus.class);
//     return result != null ? result : UserChatStatus.OFFLINE;
//  }

	/**
	 * Sends a message in a chatroom.
	 * <p>
	 * The message content is filtered through {@link NsfwFilter} before being saved.
	 * Updates the chatroom's last activity timestamp.
	 *
	 * @param dto      The message DTO containing chatroom ID and message content
	 * @param senderId The provider ID of the user sending the message
	 * @return The saved ChatMessage entity
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_FOUND} if chatroom doesn't exist
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_PARTICIPANT} if sender is not in the chatroom
	 * @throws GeneralException with {@link ErrorCode#USER_NOT_FOUND} if sender user not found
	 */
	@Transactional
	public ChatMessage sendMessage(RequestChatMessageDto dto, String senderId) {

		Chatroom chatroom = chatroomRepository.findById(dto.chatroomId()).orElseThrow(
				() -> new GeneralException(ErrorCode.CHATROOM_NOT_FOUND)
		);
		Users sender = userService.fetchUserEntityByProviderId(senderId);

		if (!chatroom.hasParticipant(sender)) {
			throw new GeneralException(ErrorCode.CHATROOM_NOT_PARTICIPANT);
		}

		String safeContent = nsfwFilter.clean(dto.content());

		ChatMessage message = new ChatMessage();
		message.setChatroom(chatroom);
		message.setSender(sender);
		message.setContent(safeContent);
		// createdAt is automatically set by @CreatedDate with UTC timezone

		chatroom.setUpdatedAt(OffsetDateTime.now());

		ChatMessage savedMessage = chatMessageRepository.save(message);

		reviveChatForUser(chatroom, sender, true);

		Users recipient = getRecipient(chatroom, senderId);
		reviveChatForUser(chatroom, recipient, false);

		return savedMessage;
	}

	private void reviveChatForUser(Chatroom chatroom, Users user, boolean isSender) {
		ChatroomUserMetadata metadata = metadataRepository
				.findByChatroomIdAndUser_ProviderId(chatroom.getId(), user.getProviderId())
				.orElseGet(() -> {
					//first time, create a new one.
					ChatroomUserMetadata newMeta = new ChatroomUserMetadata();
					newMeta.setChatroom(chatroom);
					newMeta.setUser(user);
					newMeta.setIsVisible(true);
					newMeta.setVisibleFrom(null);
					return newMeta;
				});

		// if user deleted the chat before, revive it
		if (!metadata.getIsVisible()) {
			metadata.setIsVisible(true);
			// DON'T clear visibleFrom - keep the deletion timestamp so old messages stay hidden
		}

		if (isSender) {
			metadata.setLastReadAt(Instant.now());
		}

		metadataRepository.save(metadata);
	}

	/**
	 * Helper method: finds the other user in the room.
	 */
	private Users getRecipient(Chatroom chatroom, String senderId) {
		if (chatroom.getUser1().getProviderId().equals(senderId)) {
			return chatroom.getUser2();
		} else {
			return chatroom.getUser1();
		}
	}

	/**
	 * Retrieves messages for a chatroom with pagination (most recent first).
	 * Validates access and automatically marks chatroom as read.
	 *
	 * @param chatroomId The UUID of the chatroom
	 * @param requesterId The provider ID of the user requesting the messages
	 * @param pageable Pagination parameters (page number, size)
	 * @return Page of chat messages ordered from newest to oldest
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_FOUND} if chatroom doesn't exist
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_PARTICIPANT} if requester is not in the chatroom
	 */
	@Transactional
	public Page<ChatMessage> getMessagesByChatroomSecurePaginated(UUID chatroomId, String requesterId, Pageable pageable) {
		Chatroom chatroom = chatroomRepository.findById(chatroomId)
				.orElseThrow(() -> new GeneralException(ErrorCode.CHATROOM_NOT_FOUND));

		Users requester = userService.fetchUserEntityByProviderId(requesterId);

		if (!chatroom.hasParticipant(requester)) {
			throw new GeneralException(ErrorCode.CHATROOM_NOT_PARTICIPANT);
		}

		markChatroomAsRead(chatroom.getId(), requester.getProviderId());

		return chatMessageRepository.findVisibleMessagesPaginated(chatroomId, requesterId, pageable);
	}

	/**
	 * Finds an existing chatroom between two users, or creates a new one if it doesn't exist.
	 * <p>
	 * User IDs are normalized (sorted) to ensure consistent chatroom lookup regardless
	 * of the order users are specified. Handles race conditions by catching
	 * {@link DataIntegrityViolationException} and retrying lookup.
	 *
	 * @param dto The request DTO containing both user IDs
	 * @return The existing or newly created Chatroom entity
	 * @throws GeneralException with {@link ErrorCode#CHAT_SELF_CHATROOM} if both user IDs are the same
	 * @throws GeneralException with {@link ErrorCode#USER_NOT_FOUND} if either user doesn't exist
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_CREATION_FAILED} if creation fails after race condition
	 */
	@Transactional
	public Chatroom findOrCreateChatroom(RequestChatroomDto dto) {
		List<String> listOfUser = TripappUtility.normalizeUserIds(dto.userAId(), dto.userBId());
		String user1Id = listOfUser.getFirst();
		String user2Id = listOfUser.getLast();

		//prevent creating a chatroom with yourself
		if (user1Id.equals(user2Id)) {
			throw new GeneralException(ErrorCode.CHAT_SELF_CHATROOM);
		}

		Optional<Chatroom> existingRoom = chatroomRepository.findByUser1_ProviderIdAndUser2_ProviderId(user1Id, user2Id);
		if (existingRoom.isPresent()) {
			return existingRoom.get();
		}
		boolean check = userService.checkUserExists(user1Id) && userService.checkUserExists(user2Id);
		if (!check) {
			throw new GeneralException(ErrorCode.USER_NOT_FOUND);
		}

		Users user1 = em.getReference(Users.class, user1Id);
		Users user2 = em.getReference(Users.class, user2Id);
		Chatroom chatroom = new Chatroom();
		chatroom.setUser1(user1);
		chatroom.setUser2(user2);

		try {
			return chatroomRepository.save(chatroom);
		} catch (DataIntegrityViolationException e) {
			//someone else created in parallel, fetch it again
			return chatroomRepository.findByUser1_ProviderIdAndUser2_ProviderId(user1Id, user2Id)
					.orElseThrow(() -> new GeneralException(ErrorCode.CHATROOM_CREATION_FAILED));
		}

	}

	/**
	 * Marks all messages in a chatroom as read for a specific user.
	 * <p>
	 * Uses JPA entity references (proxies) to avoid unnecessary database queries.
	 * Assumes the frontend has already validated access (via getChatHistory or getInbox).
	 * <p>
	 * <strong>Performance Optimization:</strong> This method does NOT validate chatroom existence
	 * or user participation. Validation should be done by the calling controller endpoint if needed.
	 * Frontend should only call this endpoint for chatrooms they already have access to.
	 *
	 * @param chatroomUUID The UUID of the chatroom to mark as read
	 * @param providerId The provider ID of the user marking messages as read
	 * @return The updated or created ChatroomUserMetadata entity
	 */
	@Transactional
	public ChatroomUserMetadata markChatroomAsRead(UUID chatroomUUID, String providerId){
		Optional<ChatroomUserMetadata> savedEntity = metadataRepository.findByChatroomIdAndUser_ProviderId(chatroomUUID, providerId);

		if(savedEntity.isEmpty()){
			Chatroom chatroomRef = em.getReference(Chatroom.class, chatroomUUID);
			Users userRef = em.getReference(Users.class, providerId);

			ChatroomUserMetadata entity = new ChatroomUserMetadata(chatroomRef, userRef, Instant.now());
			log.debug("Created new metadata for user {} in chatroom {}", providerId, chatroomUUID);
			return metadataRepository.save(entity);
		}

		savedEntity.get().setLastReadAt(Instant.now());
		log.debug("Updated read timestamp for user {} in chatroom {}", providerId, chatroomUUID);
		return metadataRepository.save(savedEntity.get());
	}

	/**
	 * Counts the number of unread messages for a user in a specific chatroom.
	 * <p>
	 * Unread messages are those created after the user's last read timestamp
	 * (or all messages if the user has never marked the chatroom as read).
	 * Only counts messages sent by other users, not the current user's own messages.
	 *
	 * @param chatroomUUID The UUID of the chatroom
	 * @param currentUserId The provider ID of the user to check unread messages for
	 * @return The count of unread messages (0 if none)
	 */
	@Transactional(readOnly = true)
	public Integer countUnreadMessagesByChatroom(UUID chatroomUUID, String currentUserId){
		return metadataRepository.countUnreadMessages(chatroomUUID, currentUserId);
	}


	/**
	 * Retrieves paginated chat inbox for a user, sorted by most recent activity.
	 * <p>
	 * <strong>Performance:</strong> More efficient than non-paginated version for users with many chatrooms.
	 * Sorting happens at database level using chatroom.updated_at.
	 * <p>
	 * For each chatroom, includes:
	 * <ul>
	 * <li>The other participant's preview profile</li>
	 * <li>Count of unread messages</li>
	 * <li>Last message content</li>
	 * <li>Timestamp of last activity</li>
	 * </ul>
	 *
	 * @param providerId The provider ID of the user to get inbox for
	 * @param pageable Pagination parameters (page number, size, sort)
	 * @return Page of inbox items sorted by most recent activity
	 */
	@Transactional(readOnly = true)
	public Page<InboxItemDto> getInboxPaginated(String providerId, Pageable pageable){
		Page<Chatroom> chatroomPage = metadataRepository.findMyActiveChats(providerId, pageable);

		return chatroomPage.map(chatroom -> {
			Users otherUser = chatroom.findOtherUser(providerId);
			ResponseUserPreviewProfile previewProfile = userService.fetchUserByProviderIdToPreview(otherUser.getProviderId());

			Optional<ChatMessage> lastMessageOpt = chatMessageRepository.findTopByChatroomIdOrderByCreatedAtDesc(chatroom.getId());
			String lastMessage = lastMessageOpt.map(ChatMessage::getContent).orElse(null);
			OffsetDateTime lastMessageTime = lastMessageOpt.map(ChatMessage::getCreatedAt).orElse(chatroom.getCreatedAt());

			Integer unreadMessageCount = countUnreadMessagesByChatroom(chatroom.getId(), providerId);

			return new InboxItemDto(previewProfile, chatroom.getId(), unreadMessageCount, lastMessage, lastMessageTime);
		});
	}

	// --inbox deletion --
	@Transactional
	public void deleteChat(String userId, UUID chatroomId) {
		Chatroom chatroom = chatroomRepository.findById(chatroomId)
				.orElseThrow(() -> new GeneralException(ErrorCode.CHATROOM_NOT_FOUND));

		Users user = userService.fetchUserEntityByProviderId(userId);
		if (!chatroom.hasParticipant(user)) {
			throw new GeneralException(ErrorCode.CHATROOM_NOT_PARTICIPANT);
		}

		ChatroomUserMetadata meta = metadataRepository
				.findByChatroomIdAndUser_ProviderId(chatroomId, userId)
				.orElseGet(() -> {
					ChatroomUserMetadata newMeta = new ChatroomUserMetadata();
					newMeta.setChatroom(chatroom);
					newMeta.setUser(user);
					return newMeta;
				});

		//hide from inbox and set visibility cutoff
		meta.setIsVisible(false);
		meta.setVisibleFrom(OffsetDateTime.now());

		metadataRepository.save(meta);
		log.debug("User {} deleted chat {} from their inbox", userId, chatroomId);
	}
}