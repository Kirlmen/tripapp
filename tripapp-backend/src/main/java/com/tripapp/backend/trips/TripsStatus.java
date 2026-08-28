package com.tripapp.backend.trips;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Enum representing the possible states of a trip.
 */
@Schema(
		description = "Enumeration of possible trip status values representing the lifecycle of a trip from planning to completion",
		enumAsRef = true
)
public enum TripsStatus {
	@Schema(description = "Trip is being planned but hasn't started yet. Default status for new trips.")
	PLANNED,

	@Schema(description = "Trip is currently in progress. User is actively traveling.")
	ACTIVE,

	@Schema(description = "Trip has been completed successfully. User has returned from travel.")
	COMPLETED,

	@Schema(description = "Trip was cancelled and won't take place. Trip plan was abandoned.")
	CANCELLED
}
