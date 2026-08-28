package com.tripapp.backend.presence;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.social.location.LocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.util.Map;

/**
 * Controller for handling presence heartbeat messages via WebSocket.
 * <p>
 * Receives heartbeat pings from iOS app to keep user marked as ONLINE.
 * Optionally updates location when heartbeat includes lat/lon (on app open).
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class PresenceController {
	private final PresenceService presenceService;
	private final LocationService locationService;

	/**
	 * Handles presence heartbeat messages sent to /app/presence.ping
	 * <p>
	 * Two types of heartbeats:
	 * 1. Regular ping (every 10-15s): Just {"type": "ping"} - keeps user ONLINE
	 * 2. Location update (on app open): {"type": "ping", "latitude": X, "longitude": Y}
	 * <p>
	 * <strong>Authorization:</strong> User must be authenticated via WebSocket connection.
	 * The authentication is established during the initial WebSocket handshake and stored
	 * in session attributes.
	 *
	 * @param dto Message payload containing type and optional location
	 * @param sessionAttrs WebSocket session attributes containing authenticated principal
	 * @throws GeneralException with {@link ErrorCode#CHAT_WEBSOCKET_AUTH_FAILED} if no authenticated principal found
	 */
	@MessageMapping("/presence.ping")
	public void handlePresence(@Valid @Payload HeartbeatDto dto,
	                           @Header("simpSessionAttributes") Map<String, Object> sessionAttrs) {

		var principal = (Authentication) sessionAttrs.get("principal");

		if (principal == null) {
			log.error("Presence ping received with no authenticated principal. SessionAttrs: {}", sessionAttrs);
			throw new GeneralException(ErrorCode.CHAT_WEBSOCKET_AUTH_FAILED);
		}

		String userId = principal.getName();
		presenceService.markUserOnline(userId);

		//update location if included in heartbeat
		if (dto.hasLocation()) {
			locationService.update(userId, dto.longitude(), dto.latitude());
		}
	}
}
