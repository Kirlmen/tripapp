package com.tripapp.backend.social.friendship;

/**
 * Enum representing the status of a friendship relationship.
 * Matches the PostgreSQL enum type in the database.
 */
public enum FriendshipStatus {
	/** Friendship request has been sent but not yet responded to */
	PENDING,

	/** Friendship request has been accepted by the receiver */
	ACCEPTED,

	/** Friendship request has been rejected by the receiver */
	REJECTED,

	/** One user has blocked the other */
	BLOCKED,

	/** One user has deleted the other */
	DELETED,

	/** State zero. No interaction status. */
	IDLE
}

