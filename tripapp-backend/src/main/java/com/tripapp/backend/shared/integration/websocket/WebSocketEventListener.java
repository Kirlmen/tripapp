package com.tripapp.backend.shared.integration.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.*;

/**
 * Listens to WebSocket lifecycle events for debugging and monitoring.
 * Logs connection, disconnection, transport errors, and subscription events.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class WebSocketEventListener {

	/**
	 * Triggered when a new WebSocket connection is established (after successful handshake).
	 */
	@EventListener
	public void handleWebSocketConnectEvent(SessionConnectedEvent event) {
		StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
		String sessionId = headerAccessor.getSessionId();
		String user = headerAccessor.getUser() != null ? headerAccessor.getUser().getName() : "anonymous";

		log.info("✅ WebSocket CONNECTED | Session: {} | User: {}", sessionId, user);
	}

	/**
	 * Triggered when a client subscribes to a destination (e.g., /user/queue/messages).
	 */
	@EventListener
	public void handleWebSocketSubscribeEvent(SessionSubscribeEvent event) {
		StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
		String sessionId = headerAccessor.getSessionId();
		String destination = headerAccessor.getDestination();
		String user = headerAccessor.getUser() != null ? headerAccessor.getUser().getName() : "anonymous";

		log.info("📬 WebSocket SUBSCRIBED | Session: {} | User: {} | Destination: {}",
				sessionId, user, destination);
	}

	/**
	 * Triggered when a client unsubscribes from a destination.
	 */
	@EventListener
	public void handleWebSocketUnsubscribeEvent(SessionUnsubscribeEvent event) {
		StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
		String sessionId = headerAccessor.getSessionId();
		String user = headerAccessor.getUser() != null ? headerAccessor.getUser().getName() : "anonymous";

		log.info("📭 WebSocket UNSUBSCRIBED | Session: {} | User: {}", sessionId, user);
	}

	/**
	 * Triggered when WebSocket connection is closed (clean disconnect or timeout).
	 */
	@EventListener
	public void handleWebSocketDisconnectEvent(SessionDisconnectEvent event) {
		StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
		String sessionId = headerAccessor.getSessionId();
		String user = headerAccessor.getUser() != null ? headerAccessor.getUser().getName() : "anonymous";

		// CloseStatus provides reason for disconnect
		log.warn("❌ WebSocket DISCONNECTED | Session: {} | User: {} | Close Status: {}",
				sessionId, user, event.getCloseStatus());
	}

	/**
	 * Triggered when there's a transport-level error (network issues, protocol errors).
	 * This is critical for debugging iOS/Android connection problems.
	 */
	@EventListener
	public void handleWebSocketTransportError(SessionConnectEvent event) {
		StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
		String sessionId = headerAccessor.getSessionId();

		log.error("🔥 WebSocket CONNECT ERROR | Session: {} | Headers: {}",
				sessionId, headerAccessor.toNativeHeaderMap());
	}
}

