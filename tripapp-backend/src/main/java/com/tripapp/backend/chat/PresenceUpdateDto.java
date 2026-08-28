package com.tripapp.backend.chat;

/**
 * DTO for real-time presence updates sent via WebSocket.
 * Broadcast to /topic/chatroom.{id}/presence when a participant's status changes.
 */
public record PresenceUpdateDto(
		String providerId,
		UserChatStatus status
) {}
