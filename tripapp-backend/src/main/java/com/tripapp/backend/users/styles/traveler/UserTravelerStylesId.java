package com.tripapp.backend.users.styles.traveler;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@Embeddable
@AllArgsConstructor
@EqualsAndHashCode
@NoArgsConstructor
public class UserTravelerStylesId implements Serializable {
	@Serial
	private static final long serialVersionUID = 7049571511357673376L;
	@Size(max = 255)
	@NotNull
	@Column(name = "user_provider_id", nullable = false)
	private String userProviderId;

	@NotNull
	@Column(name = "traveler_style_id", nullable = false)
	private Integer travelerStyleId;

}