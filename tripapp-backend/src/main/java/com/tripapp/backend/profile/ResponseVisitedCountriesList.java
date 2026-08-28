package com.tripapp.backend.profile;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(
		description = "A Response DTO class for Visited Country collection.",
		example = """
        {
          "countriesList": [
            "TR",
            "UK",
            "US"
          ]
        }
        """
)
public record ResponseVisitedCountriesList(

		@Schema(description = "List of the countryCode Strings.")
		List<String> countriesList
) {}
