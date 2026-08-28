package com.tripapp.backend.social.friendship;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.io.Serializable;

/**
 * Composite primary key for the Friendship entity.
 * Consists of sentuser and receiveduser provider IDs.
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class FriendshipId implements Serializable {

	/** Provider ID of the user who sent the friend request */
	@Size(max = 255)
	@Column(name = "sent_user", nullable = false)
	private String sentUser;

	/** Provider ID of the user who received the friend request */
	@Size(max = 255)
	@Column(name = "received_user", nullable = false)
	private String receivedUser;
}

