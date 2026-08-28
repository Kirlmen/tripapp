package com.tripapp.backend.trips;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for managing user trips.
 * Handles CRUD operations for trip planning and tracking.
 */
@RestController
@RequestMapping(value = "/api/trips", produces = MediaType.APPLICATION_JSON_VALUE)
@Validated
@RequiredArgsConstructor
@Tag(
		name = "Trips",
		description = "Trip Management API - Endpoints for managing user travel plans including creating, updating, retrieving, and deleting trips. " +
				"All endpoints require Bearer token authentication."
)
public class TripsController {
	private final TripsService tripsService;

	/**
	 * Retrieves all trips for the authenticated user.
	 * Optionally filters by trip status.
	 *
	 * @param authentication the authenticated user
	 * @param status         optional status filter (PLANNED, ACTIVE, COMPLETED, CANCELLED)
	 * @return list of trips matching the criteria
	 */
	@Operation(
			summary = "Get user trips",
			description = "Retrieves all trips for the authenticated user. Can optionally filter by trip status (PLANNED, ACTIVE, COMPLETED, CANCELLED). " +
					"If no status is provided, returns all trips ordered by start date in ascending order.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language"),
					@Parameter(
							name = "status",
							description = "Filter trips by status. If not provided, returns all trips.",
							schema = @Schema(implementation = TripsStatus.class),
							example = "PLANNED"
					)
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved trips",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseTrips.class)
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve trips",
					content = @Content(schema = @Schema(hidden = true))
			)
	})
	@GetMapping("")
	public ResponseEntity<List<ResponseTrips>> getAllTrips(Authentication authentication,
	                                                       @RequestParam @Nullable TripsStatus status) {
		String providerId = ((Jwt) authentication.getPrincipal()).getSubject();
		if (status == null) {
			return ResponseEntity.ok().body(
					tripsService.fetchTripsByProviderId(providerId)
			);
		} else {
			return ResponseEntity.ok().body(
					tripsService.fetchTripsByProviderId(providerId, status)
			);
		}

	}

	/**
	 * Retrieves a specific trip by its ID.
	 *
	 * @param id the unique identifier of the trip
	 * @return the trip details
	 */
	@Operation(
			summary = "Get trip by ID",
			description = "Retrieves detailed information about a specific trip using its unique identifier. " +
					"Returns complete trip information including associated trip styles.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language"),
					@Parameter(
							name = "id",
							description = "Unique identifier of the trip to retrieve",
							required = true,
							schema = @Schema(type = "integer", example = "1")
					)
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved trip",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseTrips.class)
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - Trip with the specified ID does not exist",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = @ExampleObject(name = "TRIP_NOT_FOUND", value = """
									{
									  "errorCode": "TRIP_NOT_FOUND",
									  "errorMessage": "Trip not found with the given ID."
									}
									""")
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to retrieve trip",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = @ExampleObject(name = "TRIP_CRUD_EXCEPTION", value = """
									{
									  "errorCode": "TRIP_CRUD_EXCEPTION",
									  "errorMessage": "CRUD Operation failed: {details}"
									}
									""")
					)
			)
	})
	@GetMapping("/{id}")
	public ResponseEntity<ResponseTrips> getTripByIdController(@PathVariable Integer id) {
		return ResponseEntity.ok().body(tripsService.getTripByTripId(id));
	}


	/**
	 * Creates new trips for the authenticated user.
	 *
	 * @param requestTripsList list of trips to create
	 * @param authentication   the authenticated user
	 * @return list of created trips
	 */
	@Operation(
			summary = "Create new trips",
			description = "Creates one or more trips for the authenticated user. Each trip must include country code, city, start date, end date, and status. " +
					"The system validates that trips don't overlap for the same destination. Provider ID is automatically assigned from the authentication token.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of trips to create. Each trip must contain valid country code (ISO 3-letter), city name, start date, end date, and status.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestTripsList.class)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully created trips",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseTrips.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid trip data or validation failure",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = @ExampleObject(name = "VALIDATION_FAILED", value = """
									{
									  "errorCode": "VALIDATION_FAILED",
									  "errorMessage": "Validation failed."
									}
									""")
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to save trips",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "TRIP_SAVE_FAILED", value = """
											{
											  "errorCode": "TRIP_SAVE_FAILED",
											  "errorMessage": "Failed to save trip. Please try again."
											}
											"""),
									@ExampleObject(name = "TRIP_STYLE_ASSIGNMENT_FAILED", value = """
											{
											  "errorCode": "TRIP_STYLE_ASSIGNMENT_FAILED",
											  "errorMessage": "Failed to assign trip styles. Please try again."
											}
											""")
							}
					)
			)
	})
	@PostMapping("")
	public ResponseEntity<List<ResponseTrips>> postTrips(@Valid @RequestBody RequestTripsList requestTripsList,
	                                                     Authentication authentication) {

		String providerId = ((Jwt) authentication.getPrincipal()).getSubject();
		return ResponseEntity.ok().body(
				tripsService.saveTrips(requestTripsList, providerId)
		);
	}

	/**
	 * Updates an existing trip for the authenticated user.
	 *
	 * @param dto trip data to update, including optional trip style IDs
	 * @return updated trip
	 */
	@Operation(
			summary = "Update existing trip and optionally replace trip styles",
			description = "Updates an existing trip for the authenticated user. Accepts trip details (country, city, dates, status) " +
					"and optionally trip style IDs in a single request body. " +
					"Only non-null fields in the trip data will be updated. If tripStyleId is provided, all existing trip styles " +
					"will be completely replaced with the new list. If tripStyleId is null or omitted, existing styles remain unchanged. " +
					"System-managed fields like createdAt, updatedAt, and providerId cannot be modified.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Request containing trip update data with optional trip style replacements. " +
							"If tripStyleId field is provided, existing trip styles will be completely replaced. " +
							"If tripStyleId is null or omitted, trip styles remain unchanged.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestPatchTrips.class),
							examples = {
									@ExampleObject(
											name = "Update trip with styles",
											description = "Update trip details and replace all trip styles",
											value = """
													{
													  "id": 1,
													  "countryCode": "DE",
													  "city": "Berlin",
													  "startDate": "2026-06-15",
													  "endDate": "2026-06-22",
													  "status": "PLANNED",
													  "tripStyleId": [1, 3, 5]
													}
													"""
									),
									@ExampleObject(
											name = "Update trip without modifying styles",
											description = "Update only trip details, leaving styles unchanged",
											value = """
													{
													  "id": 1,
													  "countryCode": "DE",
													  "city": "Berlin",
													  "startDate": "2026-06-15",
													  "endDate": "2026-06-22",
													  "status": "PLANNED"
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
					description = "Successfully updated trip",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseTrips.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid trip data or validation failure",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = @ExampleObject(name = "VALIDATION_FAILED", value = """
									{
									  "errorCode": "VALIDATION_FAILED",
									  "errorMessage": "Validation failed."
									}
									""")
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - Trip or trip style not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "TRIP_NOT_FOUND", value = """
											{
											  "errorCode": "TRIP_NOT_FOUND",
											  "errorMessage": "Trip not found with the given ID."
											}
											"""),
									@ExampleObject(name = "TRIP_STYLE_NOT_FOUND", value = """
											{
											  "errorCode": "TRIP_STYLE_NOT_FOUND",
											  "errorMessage": "Trip style not found with the given ID."
											}
											""")
							}
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to update trip",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "TRIP_UPDATE_FAILED", value = """
											{
											  "errorCode": "TRIP_UPDATE_FAILED",
											  "errorMessage": "Failed to update trip. Please try again."
											}
											"""),
									@ExampleObject(name = "TRIP_STYLE_ASSIGNMENT_FAILED", value = """
											{
											  "errorCode": "TRIP_STYLE_ASSIGNMENT_FAILED",
											  "errorMessage": "Failed to assign trip styles. Please try again."
											}
											""")
							}
					)
			)
	})
	@PatchMapping("")
	public ResponseEntity<ResponseTrips> patchTrips(@Valid @RequestBody RequestPatchTrips dto,
	                                                @AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok().body(
				tripsService.updateTrip(dto, jwt.getSubject())
		);
	}

	/**
	 * Deletes trips for the authenticated user.
	 *
	 * @param authentication the authenticated user
	 * @return empty response on success
	 */
	@Operation(
			summary = "Delete user trips",
			description = "Deletes all trips associated with the authenticated user. This operation is permanent and cannot be undone. " +
					"Use with caution as it removes all trip records for the user.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully deleted trips",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to delete trips",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.dto.ErrorResponseDto.class),
							examples = @ExampleObject(name = "TRIP_DELETE_FAILED", value = """
									{
									  "errorCode": "TRIP_DELETE_FAILED",
									  "errorMessage": "Failed to delete trip. Please try again."
									}
									""")
					)
			)
	})
	@DeleteMapping("")
	public ResponseEntity<?> deleteTrips(Authentication authentication) {
		String providerId = ((Jwt) authentication.getPrincipal()).getSubject();
		tripsService.deleteTrips(providerId);
		return ResponseEntity.ok().build();
	}

	/**
	 * Deletes a specific trip by its ID.
	 *
	 * @param id the unique identifier of the trip to delete
	 * @return empty response on success
	 */
	@Operation(
			summary = "Delete trip by ID",
			description = """
					Deletes a specific trip using its unique identifier. This operation is permanent and cannot be undone.
					The trip and all associated data (including trip styles) will be removed from the system.
					Use with caution as this operation is irreversible.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language"),
					@Parameter(
							name = "id",
							description = "Unique identifier of the trip to delete",
							required = true,
							schema = @Schema(type = "integer", example = "1")
					)
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully deleted trip",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - Trip with the specified ID does not exist",
					content = @Content(schema = @Schema(hidden = true))
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Failed to delete trip",
					content = @Content(schema = @Schema(hidden = true))
			)
	})
	@DeleteMapping("/{id}")
	public ResponseEntity<?> deleteTrip(@PathVariable int id, Authentication authentication) {
		String providerId = authentication.getName();
		tripsService.deleteTrip(id, providerId);
		return ResponseEntity.ok().build();
	}
}
