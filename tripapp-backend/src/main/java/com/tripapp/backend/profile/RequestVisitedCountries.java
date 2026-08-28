package com.tripapp.backend.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Wrapper class for {@linkplain RequestCountryCodes} DTO. To validate the collection's indexes, wrapper class is used.
 *
 * @param countriesList List of the {@linkplain RequestCountryCodes} passed to backend from our APIs.
 */
@Schema(
		description = "A Request DTO class to save the Visited country codes to DB.",
		example = """
				{
							"countriesList": [
									{ "countryCode": "TR" },
									{ "countryCode": "UK" },
									{ "countryCode": "US" }
							]
					}
					\s"""
)
public record RequestVisitedCountries(
		@Valid
		@NotEmpty
		@Schema(
				description = "List of Country Codes will passed to Backend server.",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		List<RequestCountryCodes> countriesList
) {}
