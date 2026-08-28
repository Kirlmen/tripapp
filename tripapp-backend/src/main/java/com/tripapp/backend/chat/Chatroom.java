package com.tripapp.backend.chat;

import com.tripapp.backend.users.Users;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "chatroom", uniqueConstraints = {
		@UniqueConstraint(name = "chatroom_user1_id_user2_id_key", columnNames = {"user1_id", "user2_id"})
})
@EntityListeners(AuditingEntityListener.class)
public class Chatroom {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false)
	private UUID id;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user1_id", nullable = false)
	private Users user1;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user2_id", nullable = false)
	private Users user2;

	@CreatedDate
	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	@LastModifiedDate
	@ColumnDefault("now()")
	@Column(name = "updated_at")
	private OffsetDateTime updatedAt;

	public boolean hasParticipant(Users user) {
		return user1.getProviderId().equals(user.getProviderId())
				|| user2.getProviderId().equals(user.getProviderId());
	}

	public Users findOtherUser(String providerId){
		if(!Objects.equals(providerId, user1.getProviderId())){
			return user1;
		}
		return  user2;
	}

}