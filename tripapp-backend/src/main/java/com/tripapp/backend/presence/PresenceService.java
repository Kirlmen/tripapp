package com.tripapp.backend.presence;

import com.tripapp.backend.chat.ChatService;
import com.tripapp.backend.chat.UserChatStatus;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import static com.tripapp.backend.shared.constants.AppConstants.CONNECTION_STATUS_CACHE_NAME;

/**
 * Service for managing user presence/online status.
 * <p>
 * Handles user online/offline state through caching and broadcasts presence updates
 * to relevant chatrooms. Integrates with WebSocket heartbeat mechanism to maintain
 * accurate real-time presence information.
 *
 * @author Volkan Bayrak
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PresenceService {
	private final CacheManager cacheManager;
	private Cache connectionStatusCache;
	private final ChatService chatService;

	/**
	 * Marks a user as online in the presence cache.
	 * <p>
	 * Called by WebSocket heartbeat mechanism to keep user's online status active.
	 * Does not broadcast to chatrooms (use {@link #setUserConnected(String)} for initial connection).
	 *
	 * @param providerId The unique provider ID of the user to mark as online
	 * @throws IllegalArgumentException if providerId is null or blank
	 */
	//TODO: broadcast to friendslist?
	public void markUserOnline(String providerId){
		if (providerId == null || providerId.isBlank()) {
			throw new IllegalArgumentException("ProviderId cannot be null or blank");
		}
		if (connectionStatusCache == null) {
			throw new IllegalStateException("Connection status cache not initialized");
		}

		connectionStatusCache.put(providerId, UserChatStatus.ONLINE);
		log.debug("User {} cached as ONLINE", providerId);
	}

	/**
	 * Initializes the connection status cache after bean construction.
	 * <p>
	 * Called automatically by Spring after dependency injection.
	 */
	@PostConstruct
	private void initCache() {
		this.connectionStatusCache = cacheManager.getCache(CONNECTION_STATUS_CACHE_NAME);
		if (connectionStatusCache != null) {
			log.info("✓ Connection status cache initialized successfully: {}", CONNECTION_STATUS_CACHE_NAME);
			log.debug("Cache implementation: {}", connectionStatusCache.getClass().getName());
		} else {
			log.error("✗ FAILED to initialize connection status cache: {}", CONNECTION_STATUS_CACHE_NAME);
		}
	}

	/**
	 * Marks a user as connected/online and broadcasts their presence to all chatrooms.
	 * <p>
	 * Called when a user establishes a WebSocket connection. The status is cached
	 * and broadcast to all chatrooms where the user is a participant.
	 *
	 * @param providerId The unique provider ID of the user connecting
	 * @throws IllegalArgumentException if providerId is null or blank
	 */
	public void setUserConnected(String providerId) {
		if (providerId == null || providerId.isBlank()) {
			throw new IllegalArgumentException("ProviderId cannot be null or blank");
		}
		if (connectionStatusCache == null) {
			throw new IllegalStateException("Connection status cache not initialized");
		}

		connectionStatusCache.put(providerId, UserChatStatus.ONLINE);
		log.info("User {} connected, cached as ONLINE", providerId);

		chatService.broadcastChatPresenceUpdate(providerId, UserChatStatus.ONLINE);
	}

	/**
	 * Marks a user as disconnected/offline and broadcasts their presence to all chatrooms.
	 * <p>
	 * Called when a user's WebSocket connection is closed. The status is evicted
	 * from cache and broadcast to all chatrooms where the user is a participant.
	 *
	 * @param providerId The unique provider ID of the user disconnecting
	 * @throws IllegalArgumentException if providerId is null or blank
	 */
	public void setUserDisconnected(String providerId) {
		if (providerId == null || providerId.isBlank()) {
			throw new IllegalArgumentException("ProviderId cannot be null or blank");
		}
		if (connectionStatusCache == null) {
			throw new IllegalStateException("Connection status cache not initialized");
		}

		connectionStatusCache.evictIfPresent(providerId);
		log.info("User {} disconnected, evicted from cache", providerId);

		chatService.broadcastChatPresenceUpdate(providerId, UserChatStatus.OFFLINE);
	}

	/**
	 * Checks if a user is currently online by querying the presence cache.
	 *
	 * @param providerId The unique provider ID of the user to check
	 * @return true if user is in cache (ONLINE), false otherwise (OFFLINE or cache not initialized)
	 */
	public boolean isUserOnline(String providerId) {
		if (connectionStatusCache == null || providerId == null || providerId.isBlank()) {
			return false;
		}
		UserChatStatus status = connectionStatusCache.get(providerId, UserChatStatus.class);
		return status != null;
	}
}
