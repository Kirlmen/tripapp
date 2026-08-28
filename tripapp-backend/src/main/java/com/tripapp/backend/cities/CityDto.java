package com.tripapp.backend.cities;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * DTO representing popular cities based on trip counts.
 * Used to display trending and popular destinations to users.
 *
 * @param city the city name
 * @param countryCode ISO 3166-1 alpha-2 country code
 * @param count number of planned trips to this destination
 */
@Schema(
		description = "Popular city destination with trip count statistics",
		example = """
				{
				  "city": "Paris",
				  "countryCode": "FR",
				  "count": 156
				}
				"""
)
public record CityDto(
		Integer id,
		@Schema(
				description = "Name of the city",
				example = "Paris"
		)
		String city,

		@Schema(
				description = "ISO 3166-1 alpha-2 country code",
				example = "FR",
				minLength = 2,
				maxLength = 2
		)
		String countryCode,
		String cityThumbnailUrl,

		@Schema(
				description = "Number of planned trips to this destination",
				example = "156",
				minimum = "0"
		)
		Integer count
) {

	public CityDto( String city, String countryCode, Integer count) {
		this(0, city, countryCode, "", count);
	}
}
