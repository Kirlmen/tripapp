package com.tripapp.backend.social.location;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

/**
 * DTO for updating user's location coordinates.
 *
 * @param longitude The longitude coordinate (must be between -180 and 180)
 * @param latitude  The latitude coordinate (must be between -90 and 90)
 * @author Volkan Bayrak
 */
public record UpdateLocationDto(
		@DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
		@DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
		double longitude,

		@DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
		@DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
		double latitude
		) {
}
