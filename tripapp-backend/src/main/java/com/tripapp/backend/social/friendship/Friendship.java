package com.tripapp.backend.social.friendship;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tripapp.backend.users.Users;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;
import java.util.Objects;


/**
 * Entity representing a friendship relationship between two users.
 * Uses a composite primary key of sentuser and receiveduser provider IDs.
 */
@Entity
@Table(name = "friendship")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Friendship {

	/** Composite primary key containing sentUser and receivedUser provider IDs */
	@EmbeddedId
	private FriendshipId id;

	/** Reference to the user who sent the friend request */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "sent_user", referencedColumnName = "provider_id", insertable = false, updatable = false)
	private Users sentUser;

	/** Reference to the user who received the friend request */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "received_user", referencedColumnName = "provider_id", insertable = false, updatable = false)
	private Users receivedUser;

	/** Current status of the friendship (e.g., pending, accepted, blocked) */
	@Enumerated(EnumType.STRING)
	@Column(name = "status", columnDefinition = "varchar(50)")
	private FriendshipStatus status;

	/** Timestamp of last update to this friendship record */
	@LastModifiedDate
	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	public static Friendship of(Users sentUser, Users receivedUser, FriendshipStatus status) {
		FriendshipId id = new FriendshipId(sentUser.getProviderId(), receivedUser.getProviderId());

		Friendship entity = new Friendship();
		entity.setId(id);
		entity.setSentUser(sentUser);
		entity.setReceivedUser(receivedUser);
		entity.setUpdatedAt(OffsetDateTime.now());
		entity.setStatus(status);
		return entity;
	}

	public String getOtherUserId(String currentUser){
		if(Objects.equals(currentUser, sentUser.getProviderId())){
			return receivedUser.getProviderId();
		}else {
			return sentUser.getProviderId();
		}
	}

}
