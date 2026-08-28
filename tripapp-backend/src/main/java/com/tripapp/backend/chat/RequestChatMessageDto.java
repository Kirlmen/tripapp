package com.tripapp.backend.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request DTO for sending a chat message.
 *
 * @param chatroomId The UUID of the chatroom to send the message to (required)
 * @param content The message content (required, max 2000 characters)
 */
public record RequestChatMessageDto(
		@NotNull(message = "Chatroom ID cannot be null")
		UUID chatroomId,

		@NotBlank(message = "Message content cannot be empty")
		@Size(max = 2000, message = "Message exceeds maximum length of 2000 characters")
		String content
) {}



