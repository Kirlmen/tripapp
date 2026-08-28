package com.tripapp.backend.social.location;

import com.tripapp.backend.users.Users;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.locationtech.jts.geom.Point;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "user_location", indexes = {
		@Index(name = "idx_user_location_geo", columnList = "location")
})
public class UserLocation {

	@Id
	@Column(name = "provider_id", nullable = false)
	private String providerId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "provider_id", nullable = false)
	private Users users;

	@NotNull
	@ColumnDefault("now()")
	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	@NotNull
	@Column(name = "location", columnDefinition = "geography(Point,4326)")
	private Point location;
}
