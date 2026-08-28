package com.tripapp.backend.users;

import com.tripapp.backend.profile.ProfileService;
import com.tripapp.backend.profile.RequestVisitedCountries;
import com.tripapp.backend.profile.ResponseVisitedCountriesList;
import com.tripapp.backend.shared.dto.ErrorResponseDto;
import com.tripapp.backend.shared.integration.r2bucket.PresignRequest;
import com.tripapp.backend.shared.integration.r2bucket.R2Response;
import com.tripapp.backend.shared.integration.r2bucket.R2Service;
import com.tripapp.backend.users.interests.RequestUserInterest;
import com.tripapp.backend.users.interests.ResponseUserInterest;
import com.tripapp.backend.users.interests.UserInterestService;
import com.tripapp.backend.users.styles.traveler.RequestUserTravelStyle;
import com.tripapp.backend.users.styles.traveler.ResponseUserTravelerStyle;
import com.tripapp.backend.users.styles.traveler.TravelerStyleService;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

/**
 * REST controller for managing user-specific resources.
 * Handles user details, avatar management, visited countries, known languages, and traveler styles.
 * All endpoints require authentication and operate on the current user (identified by JWT).
 *
 * @author Volkan Bayrak
 */
@Slf4j
@RestController
@RequestMapping(value = "/api/users", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Validated
@Tag(name = "Users", description = "User resource management API - Endpoints for managing current user's profile details, avatar, visited countries, known languages, and traveler style preferences.")
public class UsersController {

	private final UserInterestService userInterestService;
	private final UserService userService;
	private final ProfileService profileService;
	private final TravelerStyleService travelerStyleService;

	// ==================== USER DETAILS ====================

	@Operation(
			summary = "Get current user details",
			description = "Retrieves the authenticated user's basic profile information including name, username, email, date of birth, gender, and bio.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "User details successfully retrieved",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = PublicUserDto.class),
							examples = @ExampleObject(
									name = "User details",
									value = """
											{
											  "providerId": "000708.a23bcda95b1445cf83ec40bfb2865e52.1234",
											  "name": "John Doe",
											  "username": "johndoe_traveler",
											  "email": "john.doe@example.com",
											  "dateOfBirth": "1995-05-15",
											  "gender": "MALE",
											  "bio": "Adventure seeker and culture enthusiast"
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
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@GetMapping("/me")
	public ResponseEntity<PublicUserDto> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
		String providerId = jwt.getSubject();
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
				.body(userService.fetchPublicUserDetails(providerId));
	}

	@Operation(
			summary = "Update current user details",
			description = "Updates the authenticated user's profile information. Only provided fields will be updated (partial update). " +
					"Fields include name, username, date of birth, gender, and bio.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "User details to update. All fields are optional - only provided fields will be updated.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = EditUserDetailsDto.class),
							examples = @ExampleObject(
									name = "Update username and bio",
									value = """
											{
											  "username": "new_traveler_name",
											  "bio": "Exploring the world one city at a time!"
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "User details successfully updated",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = PublicUserDto.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors in request body",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@PatchMapping("/me")
	public ResponseEntity<EditUserDetailsDto> updateCurrentUser(
			@Valid @RequestBody EditUserDetailsDto userDetailsDto,
			@AuthenticationPrincipal Jwt jwt
	) {
		return ResponseEntity.ok(profileService.updateUserDetails(userDetailsDto, jwt.getSubject()));
	}

	// ==================== AVATAR MANAGEMENT ====================

	@Operation(
			summary = "Get current user's avatar URL",
			description = "Retrieves the public URL of the authenticated user's avatar image from R2 storage.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Avatar URL successfully retrieved",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = R2Response.class),
							examples = @ExampleObject(
									name = "Avatar URL",
									value = """
											{
											  "avatarUrl": "https://pub-example.r2.dev/avatars/user123.jpg"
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
					description = "User not found or avatar URL not set",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Avatar not found",
									value = """
											{
											  "apiPath": "uri=/api/users/me/avatar",
											  "httpStatus": 404,
											  "errorCode": "AVATAR_UPLOAD_FAILED",
											  "errorMessage": "User's Avatar url not found.",
											  "errorTime": "2025-11-12T14:30:45.123"
											}
											"""
							)
					)
			)
	})
	@GetMapping("/me/avatar")
	public ResponseEntity<R2Response> getAvatar(@AuthenticationPrincipal Jwt jwt) {
		String providerId = jwt.getSubject();
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
				.body(new R2Response(profileService.getAvatarUrl(providerId)));
	}

	@Operation(
			summary = "Generate presigned URL for avatar upload",
			description = "Generates a presigned URL for uploading a user avatar to R2 storage. " +
					"The presigned URL is valid for 1 minute and allows direct upload from the client. " +
					"After uploading, call the confirm endpoint to save the avatar URL to the database.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Request containing the filename for the avatar. The filename must include a valid extension (jpg, jpeg, png, webp).",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = PresignRequest.class),
							examples = @ExampleObject(
									name = "Generate presigned URL",
									value = """
											{
											  "filename": "avatar.jpg"
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Presigned upload URL successfully generated",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = R2Service.PresignedUploadResponse.class),
							examples = @ExampleObject(
									name = "Presigned URL response",
									value = """
											{
											  "uploadUrl": "https://example.r2.cloudflarestorage.com/avatars/user123.jpg?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=...",
											  "publicUrl": "https://pub-example.r2.dev/avatars/user123.jpg"
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Invalid request - unsupported file type or missing filename",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Validation error",
									value = """
											{
											  "apiPath": "uri=/api/users/me/avatar",
											  "httpStatus": 400,
											  "errorCode": "VALIDATION_FAILED",
											  "errorMessage": "Validation failed.",
											  "errorTime": "2025-11-12T14:30:45.123",
											  "fieldErrors": [
											    {
											      "field": "contentType",
											      "rejectedValue": "image/gif",
											      "message": "Content type must be image/jpeg, image/png, or image/webp"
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
					responseCode = "415",
					description = "Unsupported Media Type - invalid file extension or content type",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "STORAGE_INVALID_EXTENSION", value = """
									{
									  "errorCode": "STORAGE_INVALID_EXTENSION",
									  "errorMessage": "Invalid file extension. Only jpg, jpeg, png, and webp are allowed."
									}
									""")
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal Server Error - Failed to delete old avatar or generate URL",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "AVATAR_DELETE_FAILED", value = """
											{
											  "errorCode": "AVATAR_DELETE_FAILED",
											  "errorMessage": "Failed to delete avatar. Please try again."
											}
											"""),
									@ExampleObject(name = "STORAGE_UPLOAD_FAILED", value = """
											{
											  "errorCode": "STORAGE_UPLOAD_FAILED",
											  "errorMessage": "Failed to upload file to storage. Please try again."
											}
											""")
							}
					)
			)
	})
	@PostMapping("/me/avatar")
	public ResponseEntity<R2Service.PresignedUploadResponse> generateAvatarUploadUrl(
			@Valid @RequestBody PresignRequest presignRequest,
			@AuthenticationPrincipal Jwt jwt
	) {
		String providerId = jwt.getSubject();
		// Security note: The input filename is validated by @Pattern in PresignRequest.
		// ProfileService.generateAvatarUploadUrl() only extracts the file extension and constructs
		// a new object key using the sanitized providerId. The original filename is never
		// stored or returned in the response, eliminating XSS risk.
		R2Service.PresignedUploadResponse response = profileService.generateAvatarUploadUrl(providerId, presignRequest.filename());
		return ResponseEntity.ok().body(response);
	}

	@Operation(
			summary = "Confirm avatar upload",
			description = "Confirms that the avatar was successfully uploaded to R2 storage and saves the public URL to the database. " +
					"This endpoint should be called after the client has uploaded the file using the presigned URL obtained from POST /me/avatar.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Request containing the public URL of the uploaded avatar.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = com.tripapp.backend.shared.integration.r2bucket.RequestR2PublicUrl.class),
							examples = @ExampleObject(
									name = "Confirm avatar upload",
									value = """
											{
											  "publicUrl": "https://pub-example.r2.dev/avatars/user123.jpg"
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Avatar upload confirmed and URL successfully saved to database",
					content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Invalid public URL format or validation failed",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "STORAGE_INVALID_URL", value = """
											{
											  "errorCode": "STORAGE_INVALID_URL",
											  "errorMessage": "Invalid storage URL format."
											}
											"""),
									@ExampleObject(name = "VALIDATION_FAILED", value = """
											{
											  "errorCode": "VALIDATION_FAILED",
											  "errorMessage": "Validation failed."
											}
											""")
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
					responseCode = "404",
					description = "Avatar file not found in R2 storage",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "STORAGE_FILE_NOT_FOUND", value = """
											{
											  "errorCode": "STORAGE_FILE_NOT_FOUND",
											  "errorMessage": "File not found in storage."
											}
											"""),
									@ExampleObject(name = "AVATAR_NOT_FOUND", value = """
											{
											  "errorCode": "AVATAR_NOT_FOUND",
											  "errorMessage": "Avatar not found in storage."
											}
											""")
							}
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Failed to save avatar URL to database or R2 verification failed",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "AVATAR_VERIFICATION_FAILED", value = """
											{
											  "errorCode": "AVATAR_VERIFICATION_FAILED",
											  "errorMessage": "Avatar verification failed. The file may not exist in storage."
											}
											"""),
									@ExampleObject(name = "STORAGE_VERIFICATION_FAILED", value = """
											{
											  "errorCode": "STORAGE_VERIFICATION_FAILED",
											  "errorMessage": "Failed to verify file in storage. Please try again."
											}
											""")
							}
					)
			)
	})
	@PostMapping("/me/avatar/confirm")
	public ResponseEntity<?> confirmAvatarUpload(
			@Valid @RequestBody com.tripapp.backend.shared.integration.r2bucket.RequestR2PublicUrl dto,
			@AuthenticationPrincipal Jwt jwt
	) {
		String providerId = jwt.getSubject();
		profileService.confirmAndSavePublicAvatarUrl(providerId, dto.publicUrl());
		return ResponseEntity.ok().build();
	}

	// ==================== VISITED COUNTRIES ====================

	@Operation(
			summary = "Get user's visited countries",
			description = "Retrieves all country codes that the authenticated user has marked as visited. " +
					"Returns ISO 2-letter country codes.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved visited countries",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseVisitedCountriesList.class),
							examples = @ExampleObject(
									name = "Visited countries",
									value = """
											{
											  "countriesList": [
											    {"countryCode": "US"},
											    {"countryCode": "DE"},
											    {"countryCode": "JP"}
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
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@GetMapping("/me/visited-countries")
	public ResponseEntity<ResponseVisitedCountriesList> getVisitedCountries(@AuthenticationPrincipal Jwt jwt) {
		String providerId = jwt.getSubject();
		return ResponseEntity.ok()
				.body(new ResponseVisitedCountriesList(
						profileService.getAllCountryCodes(providerId))
				);
	}

	@Operation(
			summary = "Add visited countries",
			description = "Adds one or more country codes to the authenticated user's visited countries list. " +
					"Country codes must be valid ISO 2-letter codes (e.g., US, DE, JP). " +
					"Duplicate entries will be ignored.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of country codes to add to the visited countries list.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestVisitedCountries.class),
							examples = @ExampleObject(
									name = "Add countries",
									value = """
											{
											  "countriesList": [
											    {"countryCode": "FR"},
											    {"countryCode": "IT"}
											  ]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Countries successfully added",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseVisitedCountriesList.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors - invalid country code format",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Validation error",
									value = """
											{
											  "apiPath": "uri=/api/users/me/visited-countries",
											  "httpStatus": 400,
											  "errorCode": "VALIDATION_FAILED",
											  "errorMessage": "Validation failed.",
											  "errorTime": "2025-11-12T14:30:45.123",
											  "fieldErrors": [
											    {
											      "field": "countriesList[0].countryCode",
											      "rejectedValue": "USA",
											      "message": "size must be 2"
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
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@PostMapping("/me/visited-countries")
	public ResponseEntity<ResponseVisitedCountriesList> addVisitedCountries(
			@Valid @RequestBody RequestVisitedCountries request,
			@AuthenticationPrincipal Jwt jwt
	) {
		String providerId = jwt.getSubject();
		return ResponseEntity.ok()
				.body(profileService.saveVisitedCountries(providerId, request.countriesList()));
	}

	@Operation(
			summary = "Delete visited countries",
			description = "Removes one or more country codes from the authenticated user's visited countries list.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of country codes to remove from the visited countries list.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestVisitedCountries.class),
							examples = @ExampleObject(
									name = "Delete countries",
									value = """
											{
											  "countriesList": [
											    {"countryCode": "FR"}
											  ]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Countries successfully deleted",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseVisitedCountriesList.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors - invalid country code format",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@DeleteMapping("/me/visited-countries")
	public ResponseEntity<ResponseVisitedCountriesList> deleteVisitedCountries(
			@Valid @RequestBody RequestVisitedCountries request,
			@AuthenticationPrincipal Jwt jwt
	) {
		String providerId = jwt.getSubject();
		profileService.deleteVisitedCountries(providerId, request.countriesList());
		return ResponseEntity.ok()
				.body(new ResponseVisitedCountriesList(
						profileService.getAllCountryCodes(providerId))
				);
	}

	// ==================== KNOWN LANGUAGES ====================

	@Operation(
			summary = "Get user's known languages",
			description = "Retrieves all languages that the authenticated user speaks or understands.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved known languages",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserKnownLanguages.class)),
							examples = @ExampleObject(
									name = "Known languages",
									value = """
											[
											  {
											    "id": 1,
											    "language": "English"
											  },
											  {
											    "id": 2,
											    "language": "German"
											  }
											]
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
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@GetMapping("/me/known-languages")
	public ResponseEntity<List<ResponseUserKnownLanguages>> getKnownLanguages(@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok().body(profileService.getKnownLanguages(jwt.getSubject()));
	}

	@Operation(
			summary = "Add known languages",
			description = "Adds one or more languages to the authenticated user's known languages list. " +
					"This endpoint adds new languages without removing existing ones.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of language IDs to add to the known languages list.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserKnownLanguages.class),
							examples = @ExampleObject(
									name = "Add languages",
									value = """
											{
											  "languageIds": [3, 4, 5]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Languages successfully added",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserKnownLanguages.class))
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors in request body",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
	@PostMapping("/me/known-languages")
	public ResponseEntity<List<ResponseUserKnownLanguages>> addKnownLanguages(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestUserKnownLanguages dto
	) {
		return ResponseEntity.ok().body(profileService.saveKnownLanguages(dto, jwt.getSubject()));
	}

	@Operation(
			summary = "Replace all known languages",
			description = "Completely replaces the authenticated user's known languages list. " +
					"This endpoint removes all existing languages and adds the new ones provided. " +
					"Use this when the user wants to completely redefine their language skills.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Complete list of language IDs that should be associated with the user. " +
							"All existing languages will be replaced with this new set.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserKnownLanguages.class),
							examples = @ExampleObject(
									name = "Replace all languages",
									value = """
											{
											  "languageIds": [1, 2]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Languages successfully replaced",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserKnownLanguages.class))
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors in request body",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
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
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal Server Error - Failed to update languages",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "USER_LANGUAGE_UPDATE_FAILED", value = """
									{
									  "errorCode": "USER_LANGUAGE_UPDATE_FAILED",
									  "errorMessage": "Failed to update known languages. Please try again."
									}
									""")
					)
			)
	})
	@PutMapping("/me/known-languages")
	public ResponseEntity<List<ResponseUserKnownLanguages>> replaceKnownLanguages(
			@Valid @RequestBody RequestUserKnownLanguages dto,
			@AuthenticationPrincipal Jwt jwt
	) {
		return ResponseEntity.ok().body(profileService.updateKnownLanguages(dto, jwt.getSubject()));
	}

	@Operation(
			summary = "Delete known languages",
			description = "Removes one or more languages from the authenticated user's known languages list.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of language IDs to remove from the known languages list.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserKnownLanguages.class),
							examples = @ExampleObject(
									name = "Delete languages",
									value = """
											{
											  "languageIds": [3]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Languages successfully deleted"
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors in request body",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
	@DeleteMapping("/me/known-languages")
	public ResponseEntity<?> deleteKnownLanguages(
			@Valid @RequestBody RequestUserKnownLanguages dto,
			@AuthenticationPrincipal Jwt jwt
	) {
		profileService.deleteKnownLanguages(dto, jwt.getSubject());
		return ResponseEntity.ok().build();
	}

	// ==================== TRAVELER STYLES ====================

	@Operation(
			summary = "Get user's traveler styles",
			description = "Retrieves all traveler styles that the authenticated user has selected for their profile. " +
					"These styles represent the user's travel preferences and personality (e.g., Adventure, Luxury, Budget). " +
					"Returns an empty list if the user hasn't selected any styles yet.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved user's traveler styles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserTravelerStyle.class)),
							examples = @ExampleObject(
									name = "User traveler styles",
									value = """
											[
											  {
											    "userProviderId": "google_123456789",
											    "styleId": "1"
											  },
											  {
											    "userProviderId": "google_123456789",
											    "styleId": "3"
											  }
											]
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
			)
	})
	@GetMapping("/me/traveler-styles")
	public ResponseEntity<List<ResponseUserTravelerStyle>> getTravelerStyles(@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok().body(travelerStyleService.getUserTravelStyles(jwt.getSubject()));
	}

	@Operation(
			summary = "Add traveler styles to user profile",
			description = "Assigns one or more traveler styles to the authenticated user's profile. " +
					"This endpoint adds new styles without removing existing ones. " +
					"Users can select multiple styles to better represent their travel preferences. " +
					"If a style is already assigned to the user, it will be skipped.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of traveler style IDs to add to the user's profile. Each ID must correspond to a valid traveler style.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserTravelStyle.class),
							examples = @ExampleObject(
									name = "Add traveler styles",
									value = """
											{
											  "travelStyleId": [1, 3, 5]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully added traveler styles to user profile",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserTravelerStyle.class))
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid traveler style ID or style already assigned",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "Not Found - Traveler style does not exist",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@PostMapping("/me/traveler-styles")
	public ResponseEntity<List<ResponseUserTravelerStyle>> addTravelerStyles(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestUserTravelStyle dto
	) {
		return ResponseEntity.ok().body(travelerStyleService.saveUserTravelStyles(dto, jwt.getSubject()));
	}

	@Operation(
			summary = "Replace all user's traveler styles",
			description = "Completely replaces the authenticated user's traveler style preferences. " +
					"This endpoint removes all existing style associations and creates new ones based on the provided list. " +
					"Use this when the user wants to completely redefine their travel preferences. " +
					"Any styles not included in the request will be removed from the user's profile.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Complete list of traveler style IDs that should be associated with the user. " +
							"All existing styles will be replaced with this new set.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserTravelStyle.class),
							examples = @ExampleObject(
									name = "Replace all traveler styles",
									value = """
											{
											  "travelStyleId": [1, 2, 5]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully replaced all user's traveler styles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserTravelerStyle.class))
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid traveler style ID",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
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
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal Server Error - Failed to update styles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "USER_STYLE_UPDATE_FAILED", value = """
									{
									  "errorCode": "USER_STYLE_UPDATE_FAILED",
									  "errorMessage": "Failed to update user styles. Please try again."
									}
									""")
					)
			)
	})
	@PutMapping("/me/traveler-styles")
	public ResponseEntity<List<ResponseUserTravelerStyle>> replaceTravelerStyles(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestUserTravelStyle dto
	) {
		return ResponseEntity.ok().body(travelerStyleService.updateUserTravelerStyles(dto, jwt.getSubject()));
	}

	@Operation(
			summary = "Remove traveler styles from user profile",
			description = "Removes one or more traveler styles from the authenticated user's profile. " +
					"This endpoint deletes specific style associations without affecting other assigned styles. " +
					"Useful when a user wants to update their travel preferences by removing styles they no longer identify with.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of traveler style IDs to remove from the user's profile. Only styles that are currently assigned will be removed.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserTravelStyle.class),
							examples = @ExampleObject(
									name = "Remove traveler styles",
									value = """
											{
											  "travelStyleId": [2, 4]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully removed traveler styles from user profile"
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid traveler style ID",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "Not Found - User or traveler style association does not exist",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@DeleteMapping("/me/traveler-styles")
	public ResponseEntity<?> deleteTravelerStyles(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestUserTravelStyle dto
	) {
		travelerStyleService.deleteUserTravelStyles(dto, jwt.getSubject());
		return ResponseEntity.ok().build();
	}

	// ==================== INTERESTS ====================

	@Operation(
			summary = "Get user's interests",
			description = "Retrieves all interests that the authenticated user has selected for their profile. " +
					"Interests represent the user's hobbies, activities, and passions. " +
					"Returns an empty list if the user hasn't selected any interests yet.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved user's interests",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserInterest.class)),
							examples = @ExampleObject(
									name = "User interests",
									value = """
											[
											  {
											    "userProviderId": "google_123456789",
											    "interestId": "1"
											  },
											  {
											    "userProviderId": "google_123456789",
											    "interestId": "3"
											  }
											]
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
			)
	})
	@GetMapping("/me/interests")
	public ResponseEntity<List<ResponseUserInterest>> getUserInterests(@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok().body(userInterestService.getUserInterests(jwt.getSubject()));
	}

	@Operation(
			summary = "Add interests to user profile",
			description = "Assigns one or more interests to the authenticated user's profile. " +
					"This endpoint adds new interests without removing existing ones. " +
					"Users can select multiple interests to better represent their hobbies and passions. " +
					"If an interest is already assigned to the user, it will be skipped.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of interest IDs to add to the user's profile. Each ID must correspond to a valid interest.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserInterest.class),
							examples = @ExampleObject(
									name = "Add interests",
									value = """
											{
											  "interestIds": [1, 3, 5]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully added interests to user profile",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserInterest.class))
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid interest ID or interest already assigned",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "Not Found - Interest does not exist",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@PostMapping("/me/interests")
	public ResponseEntity<List<ResponseUserInterest>> addUserInterests(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestUserInterest dto
	) {
		return ResponseEntity.ok().body(userInterestService.saveUserInterests(dto, jwt.getSubject()));
	}

	@Operation(
			summary = "Replace all user's interests",
			description = "Completely replaces the authenticated user's interests. " +
					"This endpoint removes all existing interest associations and creates new ones based on the provided list. " +
					"Use this when the user wants to completely redefine their interests. " +
					"Any interests not included in the request will be removed from the user's profile.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Complete list of interest IDs that should be associated with the user. " +
							"All existing interests will be replaced with this new set.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserInterest.class),
							examples = @ExampleObject(
									name = "Replace all interests",
									value = """
											{
											  "interestIds": [1, 2, 5]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully replaced all user's interests",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							array = @ArraySchema(schema = @Schema(implementation = ResponseUserInterest.class))
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid interest ID",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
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
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal Server Error - Failed to update interests",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "USER_INTEREST_UPDATE_FAILED", value = """
									{
									  "errorCode": "USER_INTEREST_UPDATE_FAILED",
									  "errorMessage": "Failed to update user interests. Please try again."
									}
									""")
					)
			)
	})
	@PutMapping("/me/interests")
	public ResponseEntity<List<ResponseUserInterest>> replaceUserInterests(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestUserInterest dto
	) {
		return ResponseEntity.ok().body(userInterestService.updateUserInterests(dto, jwt.getSubject()));
	}

	@Operation(
			summary = "Remove interests from user profile",
			description = "Removes one or more interests from the authenticated user's profile. " +
					"This endpoint deletes specific interest associations without affecting other assigned interests. " +
					"Useful when a user wants to update their interests by removing ones they're no longer interested in.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "List of interest IDs to remove from the user's profile. Only interests that are currently assigned will be removed.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestUserInterest.class),
							examples = @ExampleObject(
									name = "Remove interests",
									value = """
											{
											  "interestIds": [2, 4]
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully removed interests from user profile"
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid interest ID",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "Not Found - User or interest association does not exist",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@DeleteMapping("/me/interests")
	public ResponseEntity<?> deleteUserInterests(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RequestUserInterest dto
	) {
		userInterestService.deleteUserInterests(dto, jwt.getSubject());
		return ResponseEntity.ok().build();
	}

	// ==================== SOCIAL MEDIA ====================

	@Operation(
			summary = "Get user's social media handles",
			description = "Retrieves the authenticated user's social media usernames. " +
					"Returns Instagram and TikTok usernames if they have been set. " +
					"Null values indicate the user hasn't set that particular social media handle.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved social media handles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = SocialsDto.class),
							examples = @ExampleObject(
									name = "Social media handles",
									value = """
											{
											  "instagramUsername": "johndoe_traveler",
											  "tiktokUsername": "johndoe"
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
					description = "User not found or social media handles not set",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@GetMapping("/me/socials")
	public ResponseEntity<SocialsDto> getSocialsController(
			@AuthenticationPrincipal Jwt jwt
	){
		return ResponseEntity.ok(userService.getSocials(jwt.getSubject()));
	}

	@Operation(
			summary = "Add social media handles",
			description = "Creates or adds new social media handles to the authenticated user's profile. " +
					"This endpoint is used when the user is setting their social media handles for the first time. " +
					"Usernames must follow platform-specific validation rules: " +
					"Instagram allows 1-30 characters (letters, numbers, periods, underscores), " +
					"TikTok allows 1-24 characters (letters, numbers, periods, underscores).",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Social media usernames to add. Both fields are optional - you can provide one or both.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = SocialsDto.class),
							examples = @ExampleObject(
									name = "Add social media handles",
									value = """
											{
											  "instagramUsername": "johndoe_traveler",
											  "tiktokUsername": "johndoe"
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully added social media handles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = SocialsDto.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors - Invalid username format",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Validation error",
									value = """
											{
											  "apiPath": "uri=/api/users/me/socials",
											  "httpStatus": 400,
											  "errorCode": "VALIDATION_FAILED",
											  "errorMessage": "Validation failed.",
											  "errorTime": "2025-11-12T14:30:45.123",
											  "fieldErrors": [
											    {
											      "field": "instagramUsername",
											      "rejectedValue": "invalid@username",
											      "message": "Username format is invalid"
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
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "USER_NOT_FOUND", value = """
									{
									  "errorCode": "USER_NOT_FOUND",
									  "errorMessage": "User not found. id: {providerId}"
									}
									""")
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal Server Error - Failed to update socials",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "USER_SOCIALS_UPDATE_FAILED", value = """
									{
									  "errorCode": "USER_SOCIALS_UPDATE_FAILED",
									  "errorMessage": "Failed to update social media links. Please try again."
									}
									""")
					)
			)
	})
	@PostMapping("/me/socials")
	public ResponseEntity<SocialsDto> postSocialsController(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody SocialsDto dto
	){
		return ResponseEntity.ok(userService.createSocials(jwt.getSubject(), dto));
	}

	@Operation(
			summary = "Update social media handles",
			description = "Updates existing social media handles for the authenticated user. " +
					"This endpoint performs a partial update - only the provided fields will be updated. " +
					"Use this when the user wants to modify their existing social media usernames. " +
					"Usernames must follow platform-specific validation rules.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Social media usernames to update. Only provided fields will be updated. " +
							"You can update one or both usernames.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = SocialsDto.class),
							examples = @ExampleObject(
									name = "Update Instagram only",
									value = """
											{
											  "instagramUsername": "new_username"
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully updated social media handles",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = SocialsDto.class)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors - Invalid username format",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "User not found or social media handles not set",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@PatchMapping("/me/socials")
	public ResponseEntity<SocialsDto> patchSocialsController(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody SocialsDto dto
	){
		return ResponseEntity.ok(userService.updateSocials(jwt.getSubject(), dto));
	}

	@Operation(
			summary = "Remove social media handles",
			description = "Selectively removes social media handles from the authenticated user's profile. " +
					"This endpoint allows users to remove specific social media usernames while keeping others. " +
					"Provide the usernames you want to remove in the request body. " +
					"Any usernames not included in the request will remain unchanged.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Social media usernames to remove. Only the specified handles will be deleted. " +
							"Returns the remaining social media handles after deletion.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = SocialsDto.class),
							examples = @ExampleObject(
									name = "Remove Instagram only",
									value = """
											{
											  "instagramUsername": "johndoe_traveler"
											}
											"""
							)
					)
			)
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully removed specified social media handles. Returns remaining handles.",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = SocialsDto.class),
							examples = @ExampleObject(
									name = "Remaining handles after deletion",
									value = """
											{
											  "instagramUsername": null,
											  "tiktokUsername": "johndoe"
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Validation errors - Invalid request",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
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
					description = "User not found or social media handle not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@DeleteMapping("/me/socials")
	public ResponseEntity<SocialsDto> deleteSocialsController(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody SocialsDto dto
	){
		return ResponseEntity.ok(userService.deleteSocialsSelectively(jwt.getSubject(), dto));
	}
}

