package com.tripapp.backend.profile;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;
//TODO: Event for providerId delete.
@Entity
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@Table(name = "visited_countries")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class VisitedCountry {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	private Integer id;

	@NotNull
	@Size(max = 255)
	@Column(name = "provider_id", nullable = false)
	private String providerId;

	@Size(max = 2)
	@NotNull
	@Column(name = "country_code", nullable = false, length = 2)
	private String countryCode;

	@NotNull
	@Column(name = "marked_at", nullable = false)
	@CreatedDate
	private OffsetDateTime markedAt;

	@PrePersist
	private void onPrePersist(){
		this.countryCode = this.countryCode.toUpperCase();
	}

}
