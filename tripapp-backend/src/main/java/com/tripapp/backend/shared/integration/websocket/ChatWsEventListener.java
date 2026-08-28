package com.tripapp.backend.shared.integration.websocket;

import com.tripapp.backend.chat.ChatService;
import com.tripapp.backend.chat.PresenceUpdateDto;
import com.tripapp.backend.chat.UserChatStatus;
import com.tripapp.backend.presence.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import java.security.Principal;
import java.util.UUID;

/**
 * WebSocket event listener for handling user connection and disconnection events.
 * <p>
 * Integrates with {@link PresenceService} to broadcast presence updates
 * when users connect or disconnect from WebSocket.
 *
 * @author Volkan Bayrak
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ChatWsEventListener {
	private final PresenceService presenceService;
	private final ChatService chatService;
	private final SimpMessagingTemplate messagingTemplate;

	/**
	 * Handles WebSocket session connected events.
	 * <p>
	 * Marks the user as online and broadcasts their presence status to all
	 * chatrooms where they are a participant.
	 *
	 * @param event The session connected event containing user principal
	 */
	@EventListener
	public void handleSessionConnected(SessionConnectedEvent event) {
		if (event == null) {
			log.warn("Received null SessionConnectedEvent");
			return;
		}

		Principal user = event.getUser();
		if (user != null) {
			String providerId = user.getName(); // This is jwt.getSubject() = providerId
			if (providerId != null && !providerId.isBlank()) {
				try {
					presenceService.setUserConnected(providerId);
				} catch (Exception e) {
					log.error("Failed to set user connected for providerId: {}", providerId, e);
				}
			} else {
				log.warn("Connected user has null or blank providerId");
			}
		} else {
			log.warn("SessionConnectedEvent received with null user principal");
		}
	}

	/**
	 * Handles WebSocket session disconnected events.
	 * <p>
	 * Marks the user as offline and broadcasts their presence status to all
	 * chatrooms where they are a participant.
	 *
	 * @param event The session disconnect event containing user principal
	 */
	@EventListener
	public void handleSessionDisconnected(SessionDisconnectEvent event) {
		if (event == null) {
			log.warn("Received null SessionDisconnectEvent");
			return;
		}

		Principal user = event.getUser();
		if (user != null) {
			String providerId = user.getName();
			if (providerId != null && !providerId.isBlank()) {
				try {
					presenceService.setUserDisconnected(providerId);
				} catch (Exception e) {
					log.error("Failed to set user disconnected for providerId: {}", providerId, e);
				}
			} else {
				log.warn("Disconnected user has null or blank providerId");
			}
		} else {
			log.warn("SessionDisconnectEvent received with null user principal");
		}
	}

	/**
	 * Handles WebSocket subscription events.
	 * <p>
	 * Detects when a user subscribes to a chatroom presence topic and sends
	 * the initial presence status of the other participant.
	 * This solves the "Late Joiner" problem.
	 *
	 * @param event The session subscribe event
	 */
	@EventListener
	public void handleSessionSubscribe(SessionSubscribeEvent event) {
		StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
		String destination = headerAccessor.getDestination();
		Principal user = headerAccessor.getUser();

		if (destination == null || user == null) return;

		// Check if subscribing to presence topic: /topic/chatroom.{id}/presence
		if (destination.contains("/presence") && destination.startsWith("/topic/chatroom.")) {
			// Extract UUID
			String chatroomIdStr = destination.substring("/topic/chatroom.".length(), destination.indexOf("/presence"));
			try {
				UUID chatroomId = UUID.fromString(chatroomIdStr);
				String subscriberId = user.getName();

				// Get partner ID
				String partnerId = chatService.getPartnerId(chatroomId, subscriberId);

				if (partnerId != null && presenceService.isUserOnline(partnerId)) {
					// Send ONLINE status to the subscriber
					PresenceUpdateDto update = new PresenceUpdateDto(partnerId, UserChatStatus.ONLINE);
					messagingTemplate.convertAndSend(destination, update);
					log.debug("Late Joiner Fix: Sent initial ONLINE status of {} to chatroom {}", partnerId, chatroomId);
				}

			} catch (IllegalArgumentException e) {
				// Invalid UUID or format, ignore
			} catch (Exception e) {
				log.error("Error handling presence subscription for user {}", user.getName(), e);
			}
		}
	}
}
