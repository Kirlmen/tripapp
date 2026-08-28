package com.tripapp.backend.social.location;

import com.tripapp.backend.shared.dto.ErrorResponseDto;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for managing user location data.
 * <p>
 * Handles location updates and proximity-based queries to show online users on a map.
 * All endpoints require authentication.
 *
 * @author Volkan Bayrak
 */
@RestController
@RequestMapping(value = "/api/location", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Validated
@Tag(name = "Location", description = "Location API for managing user locations and finding nearby online users on the map.")
public class LocationController {
	private final LocationService locationService;

	/**
	 * Updates or inserts the authenticated user's current location.
	 * <p>
	 * This endpoint is called when the user's location changes or when they open the app.
	 * Uses an upsert operation to either create or update the location record.
	 *
	 * @param jwt The authenticated user's JWT token
	 * @param dto The location update data containing longitude and latitude
	 * @return 200 OK on success
	 */
	@Operation(
			summary = "Update user location",
			description = "Updates or inserts the authenticated user's current location coordinates. " +
					"This endpoint is typically called when the user opens the app or their location changes.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Location coordinates to update",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = UpdateLocationDto.class),
							examples = @ExampleObject(
									name = "Location update",
									value = """
											{
											  "longitude": 13.4050,
											  "latitude": 52.5200
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Location updated successfully"
			),
			@ApiResponse(
					responseCode = "400",
					description = "Invalid coordinates provided",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(
											name = "VALIDATION_FAILED",
											value = """
													{
													  "apiPath": "uri=/api/location/upsert",
													  "httpStatus": 400,
													  "errorCode": "VALIDATION_FAILED",
													  "errorMessage": "Longitude must be between -180 and 180",
													  "errorTime": "2025-12-08T15:30:45.123456"
													}
													"""
									),
									@ExampleObject(
											name = "LOCATION_INVALID_COORDINATES",
											value = """
													{
													  "apiPath": "uri=/api/location/upsert",
													  "httpStatus": 400,
													  "errorCode": "LOCATION_INVALID_COORDINATES",
													  "errorMessage": "Invalid coordinates provided. Latitude must be between -90 and 90, longitude between -180 and 180.",
													  "errorTime": "2025-12-08T15:30:45.123456"
													}
													"""
									)
							}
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
					description = "Location update failed",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "LOCATION_UPDATE_FAILED",
									value = """
											{
											  "apiPath": "uri=/api/location/upsert",
											  "httpStatus": 500,
											  "errorCode": "LOCATION_UPDATE_FAILED",
											  "errorMessage": "Failed to update location. Please try again.",
											  "errorTime": "2025-12-08T15:30:45.123456"
											}
											"""
							)
					)
			)
	})
	@PostMapping("/upsert")
	public ResponseEntity<Void> updateLocation(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateLocationDto dto) {

		String providerId = jwt.getSubject();

		locationService.update(providerId, dto.longitude(), dto.latitude());

		return ResponseEntity.ok().build();
	}

	/**
	 * Retrieves all online users within a specified radius of given coordinates.
	 * <p>
	 * Returns a list of users who are currently online and within the specified
	 * radius of the provided coordinates. Returns an empty list if no users are found.
	 *
	 * @param jwt The authenticated user's JWT token
	 * @param dto The request containing center coordinates and search radius
	 * @return List of nearby online users with their locations (empty list if none found)
	 */
	@Operation(
			summary = "Get nearby online users",
			description = "Retrieves all online users within a specified radius of given coordinates. " +
					"Returns an empty list if no online users are found nearby. The requesting user is excluded from results.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Coordinates and radius for the proximity search",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestNearbyLocationDto.class),
							examples = @ExampleObject(
									name = "Nearby search request",
									value = """
											{
											  "longitude": 13.4050,
											  "latitude": 52.5200,
											  "radius": 5000
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Nearby users retrieved successfully (may be empty list)",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseNearbyLocationDto.class)),
							examples = {
									@ExampleObject(
											name = "Users found",
											value = """
													[
													  {
													    "userPreviewProfile": {
													      "providerId": "000708.a23bcda95b1445cf83ec40bfb2865e52.1234",
													      "name": "John Doe",
													      "username": "johndoe_traveler",
													      "avatarUrl": "https://example.com/avatar.jpg"
													    },
													    "longitude": 13.4100,
													    "latitude": 52.5150,
													    "updatedAt": "2025-12-08T15:28:30Z"
													  }
													]
													"""
									),
									@ExampleObject(
											name = "No users found",
											value = "[]"
									)
							}
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Invalid request parameters",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(
											name = "VALIDATION_FAILED - Invalid radius",
											value = """
													{
													  "apiPath": "uri=/api/location/nearby",
													  "httpStatus": 400,
													  "errorCode": "VALIDATION_FAILED",
													  "errorMessage": "Radius must be a positive value",
													  "errorTime": "2025-12-08T15:30:45.123456"
													}
													"""
									),
									@ExampleObject(
											name = "LOCATION_INVALID_RADIUS",
											value = """
													{
													  "apiPath": "uri=/api/location/nearby",
													  "httpStatus": 400,
													  "errorCode": "LOCATION_INVALID_RADIUS",
													  "errorMessage": "Invalid radius provided. Radius must be a positive value.",
													  "errorTime": "2025-12-08T15:30:45.123456"
													}
													"""
									)
							}
					)
			),
			@ApiResponse(
					responseCode = "401",
					description = "Unauthorized - Invalid or missing authentication token",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@PostMapping("/nearby")
	public ResponseEntity<List<ResponseNearbyLocationDto>> getLocations(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestNearbyLocationDto dto
	){
		return ResponseEntity.ok(locationService.getUsersInRadius(
				jwt.getSubject(),
				dto.longitude(),
				dto.latitude(),
				dto.radius()
		));
	}
}
