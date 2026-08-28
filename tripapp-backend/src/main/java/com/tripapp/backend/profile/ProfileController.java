package com.tripapp.backend.profile;


import com.tripapp.backend.shared.dto.ErrorResponseDto;
import com.tripapp.backend.users.ResponseEditProfile;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

/**
 * @author Volkan Bayrak
 */
@Slf4j
@RestController
@RequestMapping(value = "/api/profile", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Validated
@Tag(name = "Profile", description = "Profile related  endpoints for the User.")
public class ProfileController {
	private final ProfileService profileService;

	@Operation(
			tags = {"Profile"},
			description = "Fetch all user data prepared for the Profile page.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@GetMapping("")
	public ResponseEntity<ResponseProfile> getProfileData(Authentication authentication) {
		String providerId = ((Jwt) authentication.getPrincipal()).getSubject();
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
				.body(profileService.fetchProfileData(providerId));
	}

	@Operation(
			tags = {"Profile"},
			description = """
					Fetch public profile data for viewing another user's profile.
					This endpoint returns profile information WITHOUT sensitive data like email addresses.
					Use this when viewing profiles from matching results, search, or social features.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully retrieved public profile data",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponsePublicProfile.class)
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
					responseCode = "403",
					description = "Forbidden - Blocked relationship",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "PROFILE_BLOCKED_RELATIONSHIP", value = """
									{
									  "errorCode": "PROFILE_BLOCKED_RELATIONSHIP",
									  "errorMessage": "Cannot view profile - blocked relationship exists."
									}
									""")
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - User not found with the provided ID",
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
			)
	})
	@GetMapping("/{id}")
	public ResponseEntity<ResponsePublicProfile> getPublicProfileData(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
		// NOTE: IntelliJ shows XSS warning here, but this is a FALSE POSITIVE.
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
				.body(profileService.fetchPublicProfileData(jwt.getSubject(), id));
	}

	@Operation(
			tags = {"Profile"},
			description = """
					Partially update user profile data (PATCH operation).
					- Only non-null fields in the request will be updated in the database.
					- Response contains ONLY the fields that were updated, not the complete profile.
					- Null fields in the response indicate those fields were not included in the update.
					- To get the complete profile after update, call GET /api/profile.
					
					Updatable fields:
					- usersDto: User details (name, country, dateOfBirth, socials)
					- countries: Visited country codes (replaces entire list)
					- knownLanguages: Known languages (replaces entire list)
					- travelerStyles: Traveler style preferences (replaces entire list)
					- userInterest: User interests (replaces entire list)
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			},
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "Profile data to update. All fields are optional - only provided (non-null) fields will be updated.",
					required = true,
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = RequestProfile.class),
							examples = {
									@ExampleObject(
											name = "Update only name",
											description = "Updates only the user's name. Response will contain only usersDto with name field.",
											value = """
													{
													  "usersDto": {
													    "name": "John Doe"
													  }
													}
													"""
									),
									@ExampleObject(
											name = "Update name and countries",
											description = "Updates name and visited countries. Response will contain only usersDto and visitedCountryCodes.",
											value = """
													{
													  "usersDto": {
													    "name": "Jane Smith"
													  },
													  "countries": [
													    {"countryCode": "US"},
													    {"countryCode": "FR"}
													  ]
													}
													"""
									),
									@ExampleObject(
											name = "Update all fields",
											description = "Updates all profile sections. Response will contain all updated data.",
											value = """
													{
													  "usersDto": {
													    "name": "John Doe",
													    "country": "US",
													    "dateOfBirth": "1990-01-15",
													    "socialsDto": {
													      "instagramUsername": "johndoe",
													      "tiktokUsername": "johndoe"
													    }
													  },
													  "countries": [
													    {"countryCode": "US"},
													    {"countryCode": "GB"}
													  ],
													  "knownLanguages": {
													    "languageNames": ["English", "Spanish"]
													  },
													  "travelerStyles": {
													    "styleIds": ["1", "2"]
													  },
													  "userInterest": {
													    "interestIds": ["3", "4"]
													  }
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
					description = """
							Profile updated successfully. Response contains ONLY the fields that were updated.
							Fields that are null in the response were not included in the update request.
							Use GET /api/profile to retrieve the complete profile data.
							""",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseProfile.class),
							examples = @ExampleObject(
									name = "Partial update response",
									description = "Example response when only name was updated",
									value = """
											{
											  "usersDto": {
											    "name": "John Doe"
											  },
											  "visitedCountryCodes": null,
											  "tripsList": [],
											  "avatarUrl": "",
											  "knownLanguages": null,
											  "travelerStyles": null,
											  "interestList": null
											}
											"""
							)
					)),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Validation errors or update failures",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "VALIDATION_FAILED", value = """
											{
											  "errorCode": "VALIDATION_FAILED",
											  "errorMessage": "Validation failed for the provided data."
											}
											"""),
									@ExampleObject(name = "PROFILE_UPDATE_FAILED", value = """
											{
											  "errorCode": "PROFILE_UPDATE_FAILED",
											  "errorMessage": "Failed to update profile data. Please try again."
											}
											""")
							}
					)),
			@ApiResponse(
					responseCode = "404",
					description = "Not Found - User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "USER_NOT_FOUND", value = """
									{
									  "errorCode": "USER_NOT_FOUND",
									  "errorMessage": "User not found. id: {providerId}"
									}
									""")
					)),
			@ApiResponse(
					responseCode = "500",
					description = "Internal Server Error - Profile operation failed",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "VISITED_COUNTRIES_UPDATE_FAILED", value = """
											{
											  "errorCode": "VISITED_COUNTRIES_UPDATE_FAILED",
											  "errorMessage": "Failed to update visited countries. Please try again."
											}
											"""),
									@ExampleObject(name = "USER_LANGUAGE_UPDATE_FAILED", value = """
											{
											  "errorCode": "USER_LANGUAGE_UPDATE_FAILED",
											  "errorMessage": "Failed to update known languages. Please try again."
											}
											"""),
									@ExampleObject(name = "USER_STYLE_UPDATE_FAILED", value = """
											{
											  "errorCode": "USER_STYLE_UPDATE_FAILED",
											  "errorMessage": "Failed to update user styles. Please try again."
											}
											"""),
									@ExampleObject(name = "USER_INTEREST_UPDATE_FAILED", value = """
											{
											  "errorCode": "USER_INTEREST_UPDATE_FAILED",
											  "errorMessage": "Failed to update user interests. Please try again."
											}
											""")
							}
					))
	})
	@PatchMapping("")
	public ResponseEntity<ResponseEditProfile> updateProfileData(
			@RequestBody RequestProfile dto,
			@AuthenticationPrincipal Jwt jwt
	){
		// NOTE: IntelliJ shows XSS warning here, but this is a FALSE POSITIVE.
		return ResponseEntity.ok()
				.cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
				.body(profileService.updateProfileData(dto, jwt.getSubject()));
	}




}
