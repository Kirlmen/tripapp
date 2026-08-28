package com.tripapp.backend.chat;

import com.tripapp.backend.users.Users;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "chat_message", indexes = {
		@Index(name = "idx_chat_message_chatroom", columnList = "chatroom_id, created_at")
})
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class ChatMessage {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Long id;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "chatroom_id", nullable = false)
	private Chatroom chatroom;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sender_id", nullable = false)
	private Users sender;

	@NotNull
	@Column(name = "content", nullable = false, length = Integer.MAX_VALUE)
	private String content;

	@NotNull
	@CreatedDate
	@Column(name = "created_at", nullable = false)
	private OffsetDateTime createdAt;

}