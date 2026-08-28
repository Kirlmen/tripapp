package com.tripapp.backend.users.styles.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@Embeddable
@AllArgsConstructor
@EqualsAndHashCode
@NoArgsConstructor
public class TripStyleAssignmentsId implements Serializable {
	@Serial
	private static final long serialVersionUID = 5353768450339030539L;
	@NotNull
	@Column(name = "trip_id", nullable = false)
	private Integer tripId;

	@NotNull
	@Column(name = "trip_style_id", nullable = false)
	private Integer tripStyleId;

}