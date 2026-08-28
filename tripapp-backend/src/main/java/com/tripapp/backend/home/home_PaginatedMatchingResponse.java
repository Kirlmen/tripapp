package com.tripapp.backend.home;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Paginated response DTO for matching results.
 * Contains the list of matching users along with pagination metadata.
 *
 * @param results the list of matching user results for the current page
 * @param totalCount the total number of matching users available
 * @param returnedCount the number of results returned in this response
 * @param hasMore indicates if there are more results available beyond the current page
 */
@Schema(
		description = "Paginated response containing matching user results with pagination metadata",
		example = """
				{
				  "results": [
				    {
				      "user": {
				        "providerId": "000708.d56ecba95b1445cf83ec40bfb2865e51.2227",
				        "name": "Alice M.",
				        "username": "traveler_alice",
				        "travelerStyles": ["Adventure", "Culture"],
				        "knownLanguages": ["English", "German"]
				      },
				      "startDate": "2025-12-01",
				      "endDate": "2025-12-10",
				      "daysMatch": 7,
				      "score": 0.92
				    }
				  ],
				  "totalCount": 45,
				  "returnedCount": 25,
				  "hasMore": true
				}
				"""
)
public record home_PaginatedMatchingResponse(
		@Schema(
				description = "List of matching users for the requested trip destination",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		List<home_MatchingResult> results,

		@Schema(
				description = "Total number of matching users available across all pages",
				example = "45",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		int totalCount,

		@Schema(
				description = "Number of results included in this response",
				example = "25",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		int returnedCount,

		@Schema(
				description = "Indicates whether more results are available beyond the current page",
				example = "true",
				requiredMode = Schema.RequiredMode.REQUIRED
		)
		boolean hasMore
) {
}
