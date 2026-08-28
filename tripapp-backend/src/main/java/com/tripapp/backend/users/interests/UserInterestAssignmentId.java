package com.tripapp.backend.users.interests;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

/**
 * Composite primary key for user interest assignments.
 * Combines user provider ID and interest ID.
 */
@Getter
@Setter
@Embeddable
@AllArgsConstructor
@EqualsAndHashCode
@NoArgsConstructor
public class UserInterestAssignmentId implements Serializable {
	@Serial
	private static final long serialVersionUID = -8462719405829175483L;

	@Size(max = 255)
	@NotNull
	@Column(name = "user_provider_id", nullable = false)
	private String userProviderId;

	@NotNull
	@Column(name = "interest_id", nullable = false)
	private Integer interestId;

}

