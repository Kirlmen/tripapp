package com.tripapp.backend.home;

import com.tripapp.backend.cities.CityDto;
import com.tripapp.backend.matching.MatchingService;
import com.tripapp.backend.shared.dto.ErrorResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/home", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Validated
@Tag(name = "Home", description = "Home page of the app with Cities")
public class HomeController {
	private final MatchingService matchingService;
	private final HomeService homeService;

	/**
	 * Retrieves a paginated list of matching travelers for a specific city destination.
	 * Matches users based on travel preferences, overlapping dates, and compatibility scores.
	 * Results are ranked by compatibility score in descending order.
	 *
	 * @param requestDto the city search criteria including cityName, countryCode, and optional date range
	 * @param jwt the authenticated user's JWT token
	 * @param offset the number of results to skip for pagination (default: 0)
	 * @param limit the maximum number of results to return (default: 25)
	 * @return paginated response containing matching travelers with metadata
	 */
	@Operation(
			summary = "Get matching travelers for a city",
			description = """
					Retrieves a paginated, ranked list of compatible travelers for a specific city destination.
					Matching is based on travel preferences (traveler styles), overlapping trip dates, and compatibility scores.
					Results are sorted by compatibility score in descending order, showing the most compatible travelers first.
					Supports pagination via offset and limit parameters for efficient data loading.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language"),
					@Parameter(
							name = "offset",
							description = "Number of results to skip for pagination. Use 0 for the first page.",
							schema = @Schema(type = "integer", defaultValue = "0", minimum = "0"),
							example = "0"
					),
					@Parameter(
							name = "limit",
							description = "Maximum number of results to return per page",
							schema = @Schema(type = "integer", defaultValue = "25", minimum = "1"),
							example = "25"
					)
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "City and country information to find matching travelers. Optionally include date range to filter matches by trip dates.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = home_RequestCityUserMatch.class),
							examples = {
									@ExampleObject(
											name = "Basic city search",
											description = "Search for travelers planning to visit Berlin without date filtering",
											value = """
													{
													  "cityName": "Berlin",
													  "countryCode": "DE"
													}
													"""
									),
									@ExampleObject(
											name = "City search with dates",
											description = "Search for travelers with specific date range",
											value = """
													{
													  "cityName": "Berlin",
													  "countryCode": "DE",
													  "startDate": "2025-12-01",
													  "endDate": "2025-12-10"
													}
													"""
									)
							}
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved matching travelers sorted by compatibility score",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = home_PaginatedMatchingResponse.class),
							examples = @ExampleObject(
									name = "Paginated matching results",
									value = """
											{
											  "results": [
											    {
											      "user": {
											        "providerId": "000708.d56ecba95b1445cf83ec40bfb2865e51.2227",
											        "name": "Alice M.",
											        "username": "traveler_alice",
											        "country": "DE",
											        "gender": "Female",
											        "avatarUrl": "https://example.com/alice.jpg",
											        "travelerStyles": ["Adventure", "Culture"],
											        "knownLanguages": ["English", "German"]
											      },
											      "startDate": "2025-12-01",
											      "endDate": "2025-12-10",
											      "daysMatch": 7,
											      "score": 0.92
											    },
											    {
											      "user": {
											        "providerId": "000708.a23bcda95b1445cf83ec40bfb2865e52.3344",
											        "name": "Bob K.",
											        "username": "wanderlust_bob",
											        "country": "US",
											        "gender": "Male",
											        "avatarUrl": "https://example.com/bob.jpg",
											        "travelerStyles": ["Budget", "Food"],
											        "knownLanguages": ["English", "Spanish"]
											      },
											      "startDate": "2025-12-05",
											      "endDate": "2025-12-15",
											      "daysMatch": 5,
											      "score": 0.78
											    }
											  ],
											  "totalCount": 45,
											  "returnedCount": 2,
											  "hasMore": true
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid request parameters or validation failure",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Validation error",
									value = """
											{
											  "apiPath": "uri=/api/home",
											  "httpStatus": 400,
											  "errorCode": "VALIDATION_FAILED",
											  "errorMessage": "Validation failed.",
											  "errorTime": "2025-11-21T14:30:00.1234567",
											  "fieldErrors": [
											    {
											      "field": "countryCode",
											      "rejectedValue": "",
											      "message": "Country code cannot be empty"
											    }
											  ]
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - No matching users found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "MATCHING_NO_RESULTS", value = """
									{
									  "errorCode": "MATCHING_NO_RESULTS",
									  "errorMessage": "No matching users found for your criteria."
									}
									""")
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve matching travelers",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@PostMapping("")
	public ResponseEntity<home_PaginatedMatchingResponse> getUserRankingController(
			@Valid @RequestBody home_RequestCityUserMatch requestDto,
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @PositiveOrZero int offset,
			@RequestParam(defaultValue = "25") @Positive int limit) {
		String currentUserId = jwt.getSubject();

		List<home_MatchingResult> totalList = matchingService.recommendPeopleForTrip(currentUserId, requestDto);
		List<home_MatchingResult> responseList = totalList.stream()
				.skip(offset)
				.limit(limit)
				.toList();
		boolean hasMore = (totalList.size() - offset) - limit > 0;
		return ResponseEntity.ok().body(new home_PaginatedMatchingResponse(
				responseList,
				totalList.size(),
				responseList.size(),
				hasMore
				));
	}

	@Operation(
			tags = {"Home"},
			summary = "Get popular cities",
			description = """
					Retrieves the top 10 most popular destination cities based on the total number of PLANNED trips.
					Results are aggregated by city and country code, ordered by trip count in descending order.
					This endpoint helps users discover trending destinations where other travelers are planning to visit.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved popular cities",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = CityDto.class)
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve popular cities",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@GetMapping("/popular")
	public ResponseEntity<List<CityDto>> getPopularCities(){
		return ResponseEntity.ok(homeService.getPopularCities());
	}

	@Operation(
			tags = {"Home"},
			summary = "Get trending cities",
			description = """
					Retrieves cities that are currently trending based on recently created PLANNED trips.
					By default, analyzes trips created in the last 7 days to identify emerging popular destinations.
					Results are aggregated by city and country code, helping users discover destinations gaining popularity.
					This is different from popular cities as it focuses on recent activity rather than all-time counts.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved trending cities",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = CityDto.class)
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve trending cities",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@GetMapping("/trending")
	public ResponseEntity<List<CityDto>> getTrendingCities(){
		return ResponseEntity.ok(homeService.getTrendingCities());
	}
}

