package com.tripapp.backend.auth;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonAutoDetect(creatorVisibility = JsonAutoDetect.Visibility.NONE,
		fieldVisibility   = JsonAutoDetect.Visibility.NONE,
		getterVisibility  = JsonAutoDetect.Visibility.NONE,
		isGetterVisibility= JsonAutoDetect.Visibility.NONE,
		setterVisibility  = JsonAutoDetect.Visibility.NONE)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RefreshTokenDto {

	private UUID id;
	private byte[] tokenHash;
	private String providerId;
	private OffsetDateTime issuedAt;
	private OffsetDateTime lastUsedAt;
	private OffsetDateTime expiresAt;
	private Boolean revoked = false;
	private Boolean isCurrent = false;
	private RefreshToken replacedBy;
	private String ipAddress;
	private String userAgent;
	private Map<String, Object> metadata;
}
