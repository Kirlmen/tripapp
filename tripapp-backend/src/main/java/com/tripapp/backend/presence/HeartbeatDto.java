package com.tripapp.backend.presence;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

/**
 * DTO for presence heartbeat messages sent via WebSocket.
 * <p>
 * Two types of heartbeats:
 * <ul>
 *   <li><strong>Regular heartbeat (every 10-15s):</strong> Just type="ping", no location data.
 *       Keeps user marked as ONLINE with minimal battery drain.</li>
 *   <li><strong>Location update (on app open):</strong> Includes latitude and longitude.
 *       Sent once when user opens the app to update their position on the map.</li>
 * </ul>
 * <p>
 *
 * @param type      Always "ping" - identifies this as a heartbeat message
 * @param latitude  Optional - user's latitude (only sent on app open, not on regular pings)
 * @param longitude Optional - user's longitude (only sent on app open, not on regular pings)
 * @author Volkan Bayrak
 */
@JsonInclude(JsonInclude.Include.NON_NULL) // Don't serialize null lat/lon in regular pings
public record HeartbeatDto(
		String type, // Always "ping"

		@DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
		@DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
		Double latitude,

		@DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
		@DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
		Double longitude
) {
	/**
	 * Check if this heartbeat includes location data.
	 *
	 * @return true if both latitude and longitude are present
	 */
	public boolean hasLocation() {
		return latitude != null && longitude != null;
	}

	/**
	 * Factory method for creating a simple ping without location.
	 * Used for regular heartbeats (every 10-15 seconds).
	 *
	 * @return HeartbeatDto with just type="ping"
	 */
	public static HeartbeatDto ping() {
		return new HeartbeatDto("ping", null, null);
	}

	/**
	 * Factory method for creating a ping with location data.
	 * Used when app opens and user grants location permission.
	 *
	 * @param latitude  User's current latitude
	 * @param longitude User's current longitude
	 * @return HeartbeatDto with location data
	 */
	public static HeartbeatDto withLocation(double latitude, double longitude) {
		return new HeartbeatDto("ping", latitude, longitude);
	}
}

