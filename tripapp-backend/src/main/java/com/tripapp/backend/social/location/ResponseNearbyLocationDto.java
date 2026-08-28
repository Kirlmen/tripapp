package com.tripapp.backend.social.location;

import com.tripapp.backend.users.ResponseUserPreviewProfile;

import java.time.OffsetDateTime;

/**
 * DTO for representing a nearby online user with their location data.
 *
 * @param userPreviewProfile User's preview profile information
 * @param longitude          User's current longitude coordinate
 * @param latitude           User's current latitude coordinate
 * @param updatedAt          Timestamp when the location was last updated
 * @author Volkan Bayrak
 */
public record ResponseNearbyLocationDto(
		ResponseUserPreviewProfile userPreviewProfile,
		double longitude,
		double latitude,
		OffsetDateTime updatedAt
) {}
