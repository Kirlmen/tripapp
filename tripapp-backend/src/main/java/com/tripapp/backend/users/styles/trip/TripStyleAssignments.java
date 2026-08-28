package com.tripapp.backend.users.styles.trip;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.tripapp.backend.shared.constants.EnvConstants;
import com.tripapp.backend.trips.Trips;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

@Entity
@Table(name = "trip_style_assignments")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class TripStyleAssignments {
	@EmbeddedId
	private TripStyleAssignmentsId id;

	@JsonBackReference(EnvConstants.TRIP_STYLE_ASSIGNMENTS)
	@MapsId("tripId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	@JoinColumn(name = "trip_id", nullable = false)
	private Trips trip;

	@MapsId("tripStyleId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	@JoinColumn(name = "trip_style_id", nullable = false)
	private TripStyles tripStyle;

	@Column(name = "created_at")
	@CreatedDate
	private OffsetDateTime createdAt;

	public static TripStyleAssignments of(Trips trip, TripStyles style) {

		TripStyleAssignmentsId id =
				new TripStyleAssignmentsId(trip.getId(), style.getId());

		TripStyleAssignments e = new TripStyleAssignments();
		e.setId(id);
		e.setTrip(trip);
		e.setTripStyle(style);
		return e;
	}


}
