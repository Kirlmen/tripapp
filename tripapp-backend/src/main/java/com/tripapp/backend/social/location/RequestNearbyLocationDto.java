package com.tripapp.backend.social.location;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

/**
 * DTO for requesting nearby users within a specific radius.
 *
 * @param longitude The center longitude coordinate (must be between -180 and 180)
 * @param latitude  The center latitude coordinate (must be between -90 and 90)
 * @param radius    The search radius in meters (must be positive)
 * @author Volkan Bayrak
 */
public record RequestNearbyLocationDto(
		@DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
		@DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
		double longitude,

		@DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
		@DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
		double latitude,

		@Min(value = 1, message = "Radius must be a positive value")
		double radius
) {
}
