package com.tripapp.backend.auth;

import com.tripapp.backend.users.Users;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
 class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false)
	private UUID id;

	@NotNull
	@Column(name = "token_hash", nullable = false)
	private byte[] tokenHash;

	@Size(max = 255)
	@NotNull
	@Column(name = "provider_id", nullable = false)
	private String providerId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "provider_id", referencedColumnName = "provider_id", insertable = false, updatable = false)
	private Users user;

	@CreatedDate
	@NotNull
	@Column(name = "issued_at", nullable = false)
	private OffsetDateTime issuedAt;

	@LastModifiedDate
	@Column(name = "last_used_at")
	private OffsetDateTime lastUsedAt;

	@NotNull
	@Column(name = "expires_at", nullable = false)
	private OffsetDateTime expiresAt;

	@NotNull
	@ColumnDefault("false")
	@Column(name = "revoked", nullable = false)
	private Boolean revoked = false;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "replaced_by")
	private RefreshToken replacedBy;

	@Column(name = "ip_address")
	private String ipAddress;

	@Column(name = "user_agent")
	private String userAgent;

	@Column(name = "metadata")
	@JdbcTypeCode(SqlTypes.JSON)
	private Map<String, Object> metadata;

	@OneToMany(mappedBy = "replacedBy")
	private Set<RefreshToken> refreshTokens = new LinkedHashSet<>();

	@NotNull
	@ColumnDefault("false")
	@Column(name = "is_current", nullable = false)
	private Boolean isCurrent = false;

}
