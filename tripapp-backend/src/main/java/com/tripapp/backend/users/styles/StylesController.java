package com.tripapp.backend.users.styles;

import com.tripapp.backend.users.interests.InterestDto;
import com.tripapp.backend.users.interests.UserInterestService;
import com.tripapp.backend.users.styles.traveler.TravelerStyleDto;
import com.tripapp.backend.users.styles.traveler.TravelerStyleService;
import com.tripapp.backend.users.styles.trip.RequestTripStyleAssignment;
import com.tripapp.backend.users.styles.trip.TripStyleAssignmentDto;
import com.tripapp.backend.users.styles.trip.TripStyleDto;
import com.tripapp.backend.users.styles.trip.TripStyleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

/**
 * REST controller for managing traveler and trip styles.
 * Handles style blueprint retrieval and trip style assignments.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/styles", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(
		name = "Styles",
		description = "Style Management API - Endpoints for managing traveler styles and trip styles. " +
				"Trip styles define the type of trip experience (e.g., Backpacking, Museum Crawler, Night Life). " +
				"Traveler styles define user preferences for travel (e.g., nomad, luxury, budget-friendly). " +
				"These are used for matching travelers with compatible trips and other users."
)
public class StylesController {

	private final UserInterestService userInterestService;
	private final TripStyleService tripStyleService;
	private final TravelerStyleService travelerStyleService;

	/**
	 * Retrieves all available trip style blueprints.
	 * Trip styles are predefined categories that describe the nature of a trip.
	 * Results are cached for 1 hour.
	 *
	 * @return list of all trip styles with id, name, display name, and description
	 */
	@Operation(
			summary = "Get all trip styles",
			description = "Retrieves all available trip style blueprints. Trip styles are predefined categories that describe " +
					"the nature of a trip (e.g., Backpacking, Museum Crawler, Night Life, Freemium). " +
					"These styles are used when creating trips and for filtering/matching trips with users. " +
					"Response is cached for 1 hour to improve performance.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved all trip styles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = TripStyleDto.class)),
							examples = @ExampleObject(
									name = "Trip styles list",
									value = """
											[
											  {
											    "id": 1,
											    "name": "BACKPACKING_STYLE",
											    "displayName": "Backpacking Style",
											    "description": "Budget-friendly travel with a focus on authentic experiences and adventure"
											  },
											  {
											    "id": 2,
											    "name": "MUSEUM_CRAWLER",
											    "displayName": "Museum Crawler",
											    "description": "Cultural exploration focused on museums, galleries, and historical sites"
											  },
											  {
											    "id": 3,
											    "name": "NIGHT_LIFE",
											    "displayName": "Night Life",
											    "description": "Vibrant nighttime activities, clubs, bars, and entertainment"
											  }
											]
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve trip styles",
					content = @Content(schema = @Schema(hidden = true))
			)
	})
	@GetMapping("/trip-styles")
	public ResponseEntity<List<TripStyleDto>> getAllTripStylesController() {
		List<TripStyleDto> tripStyles = tripStyleService.getAllTripStyles()
				.stream()
				.map(TripStyleDto::fromEntity)
				.toList();
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofHours(1)))
				.body(tripStyles);
	}

	/**
	 * Deletes specific trip style assignments.
	 * Removes the association between trips and trip styles.
	 *
	 * @param dto list of trip-style assignment pairs to delete
	 * @return empty response on success
	 */
	@Operation(
			summary = "Delete trip style assignments",
			description = "Deletes specific trip style assignments by removing the association between trips and trip styles. " +
					"Each request item must specify both the trip ID and the trip style ID to identify which assignment to delete. " +
					"This is useful when a user wants to remove certain styles from their trip without deleting the trip itself.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of trip style assignments to delete. Each item must contain a valid trip ID and trip style ID pair.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = RequestTripStyleAssignment.class)),
							examples = @ExampleObject(
									name = "Delete assignments",
									value = """
											[
											  {
											    "tripId": 1,
											    "tripStyleId": 2
											  },
											  {
											    "tripId": 1,
											    "tripStyleId": 5
											  }
											]
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully deleted trip style assignments",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid trip ID or trip style ID",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - Trip or trip style assignment does not exist",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to delete assignments",
					content = @Content(schema = @Schema(hidden = true))
			)
	})
	@DeleteMapping("/trip-styles")
	public ResponseEntity<?> deleteTripStylesController(
			@Valid @RequestBody List<RequestTripStyleAssignment> dto) {
		tripStyleService.deleteStyleAssignments(dto);
		return ResponseEntity.ok().build();
	}

	/**
	 * Adds new trip style assignments.
	 * Associates trip styles with existing trips.
	 *
	 * @param dtoList list of trip-style pairs to create
	 * @return list of created trip style assignments
	 */
	@Operation(
			summary = "Add trip style assignments",
			description = "Creates new trip style assignments by associating trip styles with existing trips. " +
					"Each trip can have multiple styles (maximum 3 recommended). " +
					"This endpoint adds styles to a trip without removing existing ones. " +
					"If you want to replace all styles, use the PATCH /api/trips endpoint instead.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of trip style assignments to create. Each item must contain a valid trip ID and trip style ID. " +
							"The trip must exist and belong to the authenticated user.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = RequestTripStyleAssignment.class)),
							examples = @ExampleObject(
									name = "Add assignments",
									value = """
											[
											  {
											    "tripId": 1,
											    "tripStyleId": 1
											  },
											  {
											    "tripId": 1,
											    "tripStyleId": 3
											  }
											]
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully created trip style assignments",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = TripStyleAssignmentDto.class))
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid trip ID or trip style ID, or assignment already exists",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - Trip or trip style does not exist",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to create assignments",
					content = @Content(schema = @Schema(hidden = true))
			)
	})
	@PostMapping("/trip-styles")
	public ResponseEntity<List<TripStyleAssignmentDto>> addTripStyleToTrip(@Valid @RequestBody List<RequestTripStyleAssignment> dtoList) {
		List<TripStyleAssignmentDto> assignments = tripStyleService.addTripStyleAssignments(dtoList)
				.stream()
				.map(TripStyleAssignmentDto::fromEntity)
				.toList();
		return ResponseEntity.ok()
				.body(assignments);
	}

	/**
	 * Retrieves all available traveler style blueprints.
	 * Traveler styles define user preferences for how they like to travel.
	 * Results are cached for 1 hour.
	 *
	 * @return list of all traveler styles with id, name, display name, and description
	 */
	@Operation(
			summary = "Get all traveler styles",
			description = "Retrieves all available traveler style blueprints. Traveler styles define user preferences " +
					"for how they like to travel (e.g., nomad, luxury seeker, budget traveler). " +
					"Users can select multiple traveler styles to better describe their travel personality. " +
					"These styles are used for matching users with compatible trips and other travelers. " +
					"Response is cached for 1 hour to improve performance.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved all traveler styles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = TravelerStyleDto.class)),
							examples = @ExampleObject(
									name = "Traveler styles list",
									value = """
											[
											  {
											    "id": 1,
											    "name": "TRAVELER_PLACEHOLDER_1",
											    "displayName": "Placeholder Name 1",
											    "description": "Placeholder description 1"
											  },
											  {
											    "id": 2,
											    "name": "TRAVELER_PLACEHOLDER_2",
											    "displayName": "Placeholder Name 2",
											    "description": "Placeholder description 2"
											  }
											]
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve traveler styles",
					content = @Content(schema = @Schema(hidden = true))
			)
	})
	@GetMapping("/travel-styles")
	public ResponseEntity<List<TravelerStyleDto>> getAllTravelerStylesController() {
		List<TravelerStyleDto> travelerStyles = travelerStyleService.getAllTravelerStyles()
				.stream()
				.map(TravelerStyleDto::fromEntity)
				.toList();
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofHours(1)))
				.body(travelerStyles);
	}

	/**
	 * Retrieves all available interest blueprints.
	 * Interests are predefined categories that describe user hobbies, activities, and passions.
	 * Results are cached for 1 hour.
	 *
	 * @return list of all interests with id, name, and description
	 */
	@Operation(
			summary = "Get all interests",
			description = "Retrieves all available interest blueprints. Interests are predefined categories that describe " +
					"user hobbies, activities, and passions (e.g., Hiking, Photography, Cooking). " +
					"These interests are used for user profiling and matching users with similar interests. " +
					"Response is cached for 1 hour to improve performance.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved all interests",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = InterestDto.class)),
							examples = @ExampleObject(
									name = "Interests list",
									value = """
											[
											  {
											    "id": 1,
											    "interestName": "HIKING",
											    "interestDescription": "Outdoor hiking and trekking activities"
											  },
											  {
											    "id": 2,
											    "interestName": "PHOTOGRAPHY",
											    "interestDescription": "Taking photos and capturing moments during travel"
											  },
											  {
											    "id": 3,
											    "interestName": "COOKING",
											    "interestDescription": "Learning and experiencing local cuisine and cooking techniques"
											  }
											]
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve interests",
					content = @Content(schema = @Schema(hidden = true))
			)
	})
	@GetMapping("/interests")
	public ResponseEntity<List<InterestDto>> getAllInterestsController() {
		List<InterestDto> interests = userInterestService.getAllInterests()
				.stream()
				.map(InterestDto::fromEntity)
				.toList();
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofHours(1)))
				.body(interests);
	}
}
