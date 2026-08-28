package com.tripapp.backend.chat;

import java.time.OffsetDateTime;

public record ResponseChatMessageDto(
		Long id,
		String senderId,
		String content,
		OffsetDateTime createdAt) {}