package com.tripapp.backend.trips;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.tripapp.backend.shared.constants.EnvConstants;
import com.tripapp.backend.users.styles.trip.TripStyleAssignments;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Entity representing a user's trip.
 * Contains trip details including destination, dates, and status.
 */
@Entity
@Table(name = "trips")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Trips {
	/** Unique identifier for the trip */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Integer id;

	/** User's provider ID (from authentication) */

	@Size(max = 255)
	@NotNull
	@Column(name = "provider_id", nullable = false)
	private String providerId;

	/** ISO 2-letter country code (Alpha-2) */
	@Size(min = 2, max = 2)
	@NotNull
	@Column(name = "country_code", nullable = false, length = 2)
	private String countryCode;

	/** Trip start date */
	@NotNull
	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;

	/** Trip end date */
	@NotNull
	@Column(name = "end_date", nullable = false)
	private LocalDate endDate;

	/** Current status of the trip */
	@Enumerated(EnumType.STRING)
	@ColumnDefault("'PLANNED'")
	@Column(name = "status", length = 20)
	private TripsStatus status;

	/** Timestamp when the trip was created */
	@NotNull
	@Column(name = "created_at", nullable = false)
	@CreatedDate
	private OffsetDateTime createdAt;

	/** Timestamp when the trip was last updated */
	@Column(name = "updated_at")
	@LastModifiedDate
	private OffsetDateTime updatedAt;

	/** City name within the country */
	@Size(max = 255)
	@NotNull
	@Column(name = "city", nullable = false)
	private String city;

	@JsonManagedReference(EnvConstants.TRIP_STYLE_ASSIGNMENTS)
	@OneToMany(
			mappedBy = "trip",
			cascade = CascadeType.ALL,
			orphanRemoval = true,
			fetch   = FetchType.LAZY
	)
	private Set<TripStyleAssignments> tripStyleAssignments = new LinkedHashSet<>();

	public Trips(LocalDate startDate, LocalDate endDate, TripsStatus status) {
		this.startDate = startDate;
		this.endDate = endDate;
		this.status = status;
	}

	@PrePersist
	@PreUpdate
	private void normalizeCountryCode() {
		if (this.countryCode != null) {
			this.countryCode = this.countryCode.toUpperCase();
		}
		if (this.city != null) {
			// Normalize city: trim whitespace and capitalize first letter of each word
			this.city = this.city.trim();
		}
	}
}
