package com.tripapp.backend.chat;

import com.tripapp.backend.users.Users;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "chatroom_user_metadata", uniqueConstraints = {
		@UniqueConstraint(name = "chatroom_user_metadata_chatroom_id_user_id_key", columnNames = {"chatroom_id", "user_id"})
})
@NoArgsConstructor
public class ChatroomUserMetadata {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "chatroom_id")
	private Chatroom chatroom;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private Users user;

	@Column(name = "last_read_at")
	private Instant lastReadAt;

	@NotNull
	@ColumnDefault("true")
	@Column(name = "is_visible", nullable = false)
	private Boolean isVisible = true;

	@Column(name = "visible_from")
	private OffsetDateTime visibleFrom;

	public ChatroomUserMetadata(Chatroom chatroom, Users user, Instant lastReadAt) {
		this.chatroom = chatroom;
		this.user = user;
		this.lastReadAt = lastReadAt;
	}
}