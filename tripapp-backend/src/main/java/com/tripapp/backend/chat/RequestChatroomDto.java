package com.tripapp.backend.chat;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for creating or retrieving a chatroom between two users.
 *
 * @param userAId First user's provider ID (required)
 * @param userBId Second user's provider ID (required)
 */
public record RequestChatroomDto(
		@NotBlank(message = "User A ID cannot be blank")
		String userAId,

		@NotBlank(message = "User B ID cannot be blank")
		String userBId
) {}
