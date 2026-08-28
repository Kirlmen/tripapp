package com.tripapp.backend.chat;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ChatroomUserMetadataRepository extends JpaRepository<ChatroomUserMetadata, Long> {

	Optional<ChatroomUserMetadata> findByChatroomIdAndUser_ProviderId(UUID chatroomId, String userId);

	//todo: why this is here?
	@Query(value = """
        SELECT COUNT(*) FROM chat_message cm
        JOIN chatroom_user_metadata meta ON meta.chatroom_id = cm.chatroom_id
        WHERE meta.user_id = :currentUser
          AND cm.chatroom_id = :chatroomUUID
          AND cm.sender_id != :currentUser
          AND (meta.last_read_at IS NULL OR cm.created_at > meta.last_read_at)
          AND (meta.visible_from IS NULL OR cm.created_at > meta.visible_from)
    """, nativeQuery = true)
	Integer countUnreadMessages(UUID chatroomUUID, String currentUser);

	@Query("SELECT m.chatroom FROM ChatroomUserMetadata m " +
			"WHERE m.user.providerId = :userId " +
			"AND m.isVisible = true " +
			"ORDER BY m.chatroom.updatedAt DESC")
	Page<Chatroom> findMyActiveChats(String userId, Pageable pageable);
}