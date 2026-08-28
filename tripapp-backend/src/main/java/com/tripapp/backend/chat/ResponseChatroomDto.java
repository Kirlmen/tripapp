package com.tripapp.backend.chat;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO for {@link Chatroom}
 */
public record ResponseChatroomDto(UUID id) implements Serializable {
}