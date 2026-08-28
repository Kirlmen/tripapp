package com.tripapp.backend.chat;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

	Optional<ChatMessage> findTopByChatroomIdOrderByCreatedAtDesc(UUID chatroomId);

	Page<ChatMessage> findByChatroomIdAndCreatedAtAfterOrderByCreatedAtDesc(UUID chatroomId, OffsetDateTime createdAtAfter,
	                                                                        Pageable pageable);

	/**
	 * Fetches messages for a chatroom while filtering out history deleted by the user.
	 * <p>
	 * Logic:
	 * 1. Joins Message with UserMetadata.
	 * 2. Checks if the metadata belongs to the current requesting user.
	 * 3. Filters: If 'visibleFrom' is NULL, show all. If NOT NULL, show only messages created AFTER that date.
	 * <p>
	 * Returns messages in reverse chronological order (newest first) for pagination.
	 * Page 0 contains the most recent messages - client should reverse the array for display.
	 * This follows the standard chat pagination pattern (WhatsApp, Telegram, etc.)
	 */
	@Query("""
           SELECT m FROM ChatMessage m
           JOIN ChatroomUserMetadata meta ON meta.chatroom.id = m.chatroom.id
           WHERE m.chatroom.id = :chatroomId
             AND meta.user.providerId = :userId
             AND (meta.visibleFrom IS NULL OR m.createdAt > meta.visibleFrom)
           ORDER BY m.createdAt DESC
       """)
	Page<ChatMessage> findVisibleMessagesPaginated(@Param("chatroomId") UUID chatroomId,
	                                               @Param("userId") String userId,
	                                               Pageable pageable);

}