package com.tripapp.backend.cities;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

/**
 * Entity representing a city image/thumbnail for trip destinations.
 * Stores images for capitals and top tourist cities with fallback support.
 */
@Entity
@Table(name = "city_images")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@Schema(
		description = "City image/thumbnail for trip destinations. " +
				"Includes capitals and top tourist cities. " +
				"Other cities fall back to their country's capital image.",
		example = """
				{
				  "id": 1,
				  "cityName": "Berlin",
				  "countryCode": "DE",
				  "isCapital": true,
				  "isTopDestination": true,
				  "imageThumbnailUrl": "https://r2.example.com/cities/thumbs/berlin.jpg",
				  "priority": 100
				}
				"""
)
public class CityImage {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id", nullable = false)
	@Schema(description = "Unique identifier for the city image", example = "1")
	private Integer id;

	@Size(max = 255)
	@NotNull
	@Column(name = "city_name", nullable = false)
	@Schema(description = "Name of the city", example = "Berlin", maxLength = 255)
	private String cityName;

	@Size(max = 2)
	@NotNull
	@Column(name = "country_code", nullable = false, length = 2)
	@Schema(description = "ISO 2-letter country code (Alpha-2)", example = "DE", maxLength = 2)
	private String countryCode;

	@NotNull
	@Column(name = "is_capital", nullable = false)
	@Schema(description = "Whether this city is a country capital", example = "true")
	private Boolean isCapital = false;

	@NotNull
	@Column(name = "is_top_destination", nullable = false)
	@Schema(description = "Whether this is a top tourist destination", example = "true")
	private Boolean isTopDestination = false;

	@Size(max = 512)
	@Column(name = "image_thumbnail_url", length = 512)
	@Schema(description = "Compressed thumbnail URL (~1MB) for mobile apps", example = "https://r2.example.com/cities/thumbs/berlin.jpg")
	private String imageThumbnailUrl;

	@NotNull
	@Column(name = "priority", nullable = false)
	@Schema(description = "Priority level for fallback ordering. Higher = more specific", example = "100")
	private Integer priority = 0;

	@CreatedDate
	@Column(name = "created_at", nullable = false, updatable = false)
	@Schema(description = "Timestamp when the city image was created")
	private OffsetDateTime createdAt;

	@LastModifiedDate
	@Column(name = "updated_at")
	@Schema(description = "Timestamp when the city image was last updated")
	private OffsetDateTime updatedAt;

}

