package com.tripapp.backend.chat;

import com.tripapp.backend.users.ResponseUserPreviewProfile;

import java.time.OffsetDateTime;
import java.util.UUID;

public record InboxItemDto(
		ResponseUserPreviewProfile previewProfile,
		UUID chatroomId,
		Integer unreadMessageCount,
		String lastMessage,
		OffsetDateTime lastMessageTime
) {
}
