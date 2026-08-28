package com.tripapp.backend.social;


import com.tripapp.backend.shared.dto.ErrorResponseDto;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.social.friendship.Friendship;
import com.tripapp.backend.social.friendship.FriendshipService;
import com.tripapp.backend.social.friendship.ResponseFriendshipDto;
import com.tripapp.backend.users.ResponseUserPreviewProfile;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for managing social features including friendships, blocking, and friend lists.
 * Handles all friendship lifecycle operations: sending requests, accepting/rejecting, unfriending, and blocking.
 * Implements one-relationship-per-user-pair model with soft delete strategy for matching algorithm history.
 *
 * @author Volkan Bayrak
 */
@RestController
@RequestMapping(value = "/api/social", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Validated
@Tag(name = "Social", description = "Social features API - Endpoints for managing friendships, blocking users, and retrieving friend lists.")
public class SocialController {
	private final FriendshipService friendshipService;

	// ==================== FRIENDSHIP STATUS ====================

	@Operation(
			summary = "Get friendship status with a user",
			description = "Retrieves the current friendship relationship status between the authenticated user and the specified user. " +
					"Returns the direction of the relationship (who sent to whom) and current status (PENDING, ACCEPTED, BLOCKED, etc.).",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the user to check friendship status with", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Friendship status successfully retrieved",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseFriendshipDto.class),
							examples = @ExampleObject(
									name = "Pending friend request",
									value = """
											{
											  "sentUser": "000708.a23bcda95b1445cf83ec40bfb2865e52.1234",
											  "receivedUser": "000708.b34cdef12c3456gh89fg50chc3976f63.5678",
											  "status": "PENDING"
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
					description = "No friendship relationship exists between these users",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class)
					)
			)
	})
	@GetMapping("/friends/{id}")
	public ResponseEntity<ResponseFriendshipDto> getFriendshipStatus(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		Friendship friendship = friendshipService.getLatestFriendshipStatus(jwt.getSubject(), id)
				.orElseThrow(() -> new GeneralException(ErrorCode.RESOURCE_NOT_FOUND));

		return ResponseEntity.ok().body(new ResponseFriendshipDto(
				friendship.getId().getSentUser(),
				friendship.getId().getReceivedUser(),
				friendship.getStatus()));
	}

	// ==================== SEND FRIEND REQUEST ====================

	@Operation(
			summary = "Send a friend request",
			description = "Sends a friend request from the authenticated user to the specified user. " +
					"**Smart dual-pending detection**: If the target user already sent a pending request to you, both users automatically become friends (status: ACCEPTED). " +
					"Allows retrying if previous request was REJECTED or DELETED. Prevents sending if blocked or already friends.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the user to send friend request to", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Friend request sent successfully (or auto-accepted if reciprocal pending existed)",
					content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot send to yourself, already friends, or already pending",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "Self request", value = """
											{
											  "errorCode": "FRIENDSHIP_SELF_REQUEST",
											  "errorMessage": "Cannot send friend request to yourself."
											}
											"""),
									@ExampleObject(name = "Already friends", value = """
											{
											  "errorCode": "FRIENDSHIP_ALREADY_EXISTS",
											  "errorMessage": "You are already friends with this user."
											}
											"""),
									@ExampleObject(name = "Already pending", value = """
											{
											  "errorCode": "FRIENDSHIP_ALREADY_PENDING",
											  "errorMessage": "Friend request already pending."
											}
											""")
							}
					)
			),
			@ApiResponse(
					responseCode = "403",
					description = "Forbidden - User has blocked you",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(name = "Blocked by user", value = """
									{
									  "errorCode": "FRIENDSHIP_BLOCKED_BY_USER",
									  "errorMessage": "Cannot send request - user has blocked you."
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
			)
	})
	@PostMapping("/friends/{id}")
	public ResponseEntity<?> sendFriendRequest(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		friendshipService.sendFriendRequest(jwt.getSubject(), id);
		return ResponseEntity.ok().build();
	}

	// ==================== ACCEPT FRIEND REQUEST ====================

	@Operation(
			summary = "Accept a friend request",
			description = "Accepts a pending friend request from the specified user. Changes status from PENDING to ACCEPTED. " +
					"Returns the profile of the new friend.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the user who sent the friend request", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Friend request accepted successfully. No response body returned."
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot accept yourself or request status is not PENDING",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "Self request", value = """
											{
											  "errorCode": "FRIENDSHIP_SELF_REQUEST",
											  "errorMessage": "Cannot send friend request to yourself."
											}
											"""),
									@ExampleObject(name = "Cannot accept", value = """
											{
											  "errorCode": "FRIENDSHIP_CANNOT_ACCEPT",
											  "errorMessage": "Cannot accept this friend request."
											}
											""")
							}
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not found - No pending request exists from this user",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "No pending request",
									value = """
											{
											  "errorCode": "FRIENDSHIP_NO_PENDING_REQUEST",
											  "errorMessage": "No pending friend request found from this user."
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
			)
	})
	@PutMapping("/friends/{id}/accept")
	public ResponseEntity<?> acceptFriendRequest(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		friendshipService.acceptFriendship(id, jwt.getSubject());
		return ResponseEntity.ok().build();
	}

	// ==================== REJECT FRIEND REQUEST ====================

	@Operation(
			summary = "Reject a friend request",
			description = "Rejects a pending friend request from the specified user. Sets status to REJECTED (soft delete). " +
					"Rejected friendships are kept in the database for matching algorithm history to avoid re-matching recently rejected pairs.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the user who sent the friend request to reject", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Friend request rejected successfully",
					content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot reject yourself or request status is not PENDING",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "Self request", value = """
											{
											  "errorCode": "FRIENDSHIP_SELF_REQUEST",
											  "errorMessage": "Cannot send friend request to yourself."
											}
											"""),
									@ExampleObject(name = "Cannot reject", value = """
											{
											  "errorCode": "FRIENDSHIP_CANNOT_REJECT",
											  "errorMessage": "Cannot reject this friend request."
											}
											""")
							}
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not found - No pending request exists from this user",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "No pending request",
									value = """
											{
											  "errorCode": "FRIENDSHIP_NO_PENDING_REQUEST",
											  "errorMessage": "No pending friend request found from this user."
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
			)
	})
	@PutMapping("/friends/{id}/reject")
	public ResponseEntity<?> rejectFriendRequest(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		friendshipService.rejectFriendship(id, jwt.getSubject());
		return ResponseEntity.ok().build();
	}

	// ==================== UNFRIEND ====================

	@Operation(
			summary = "Unfriend a user",
			description = "Removes an existing friendship with the specified user. Sets status to DELETED (soft delete). " +
					"Deleted friendships are kept for matching algorithm to prevent immediate re-matching. Works in either direction (either user can initiate).",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the friend to remove", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Successfully unfriended the user",
					content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot unfriend yourself or not currently friends",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "Self request", value = """
											{
											  "errorCode": "FRIENDSHIP_SELF_REQUEST",
											  "errorMessage": "Cannot send friend request to yourself."
											}
											"""),
									@ExampleObject(name = "Not friends", value = """
											{
											  "errorCode": "FRIENDSHIP_NOT_FRIENDS",
											  "errorMessage": "You are not friends with this user."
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
			)
	})
	@DeleteMapping("/friends/{id}")
	public ResponseEntity<?> unfriendUser(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		friendshipService.unfriend(jwt.getSubject(), id);
		return ResponseEntity.ok().build();
	}

	// ==================== BLOCK USER ====================

	@Operation(
			summary = "Block a user",
			description = "Blocks the specified user, preventing all future interactions. Creates or updates relationship to BLOCKED status. " +
					"Automatically cleans up any reciprocal relationship (blocked user's requests become irrelevant). " +
					"Can be used on any user regardless of current friendship status.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the user to block", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "User blocked successfully",
					content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot block yourself",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Self request",
									value = """
											{
											  "errorCode": "FRIENDSHIP_SELF_REQUEST",
											  "errorMessage": "Cannot send friend request to yourself."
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
			)
	})
	@PutMapping("/friends/{id}/block")
	public ResponseEntity<?> blockUser(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		friendshipService.blockUser(jwt.getSubject(), id);
		return ResponseEntity.ok().build();
	}

	// ==================== UNBLOCK USER ====================

	@Operation(
			summary = "Unblock a user",
			description = "Removes a block on the specified user. Hard deletes the BLOCKED relationship, returning both users to neutral state (no relationship). " +
					"After unblocking, either user can send friend requests again.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the user to unblock", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "User unblocked successfully",
					content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot unblock yourself or current status is not BLOCKED",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "Self request", value = """
											{
											  "errorCode": "FRIENDSHIP_SELF_REQUEST",
											  "errorMessage": "Cannot send friend request to yourself."
											}
											"""),
									@ExampleObject(name = "Not blocked", value = """
											{
											  "errorCode": "FRIENDSHIP_NOT_BLOCKED",
											  "errorMessage": "This user is not blocked."
											}
											""")
							}
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not found - No relationship exists with this user",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Not found",
									value = """
											{
											  "errorCode": "FRIENDSHIP_NOT_FOUND",
											  "errorMessage": "Friendship relationship not found."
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
			)
	})
	@PutMapping("/friends/{id}/unblock")
	public ResponseEntity<?> unblockUser(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		friendshipService.unblockUser(jwt.getSubject(), id);
		return ResponseEntity.ok().build();
	}

	// ==================== CANCEL FRIEND REQUEST ====================

	@Operation(
			summary = "Cancel a pending friend request",
			description = "Cancels a PENDING friend request that the authenticated user sent. Hard deletes the request (no history kept for cancelled requests). " +
					"Only the sender can cancel their own pending requests.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "id", description = "Provider ID of the user to whom the request was sent", required = true, example = "000708.a23bcda95b1445cf83ec40bfb2865e52.1234"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Friend request cancelled successfully",
					content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot cancel yourself or request status is not PENDING",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(name = "Self request", value = """
											{
											  "errorCode": "FRIENDSHIP_SELF_REQUEST",
											  "errorMessage": "Cannot send friend request to yourself."
											}
											"""),
									@ExampleObject(name = "Cannot cancel", value = """
											{
											  "errorCode": "FRIENDSHIP_CANNOT_CANCEL",
											  "errorMessage": "Cannot cancel this friend request."
											}
											""")
							}
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Not found - No pending request found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "No pending request",
									value = """
											{
											  "errorCode": "FRIENDSHIP_NO_PENDING_REQUEST",
											  "errorMessage": "No pending friend request found from this user."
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
			)
	})
	@DeleteMapping("/friends/{id}/cancel")
	public ResponseEntity<?> cancelFriendRequest(
			@PathVariable String id,
			@AuthenticationPrincipal Jwt jwt) {
		friendshipService.cancelFriendRequest(jwt.getSubject(), id);
		return ResponseEntity.ok().build();
	}

	// ==================== GET FRIENDS LIST ====================

	@Operation(
			summary = "Get friends list",
			description = "Retrieves the authenticated user's complete friends list. Returns only ACCEPTED friendships. " +
					"**Cached response**: Friend lists are cached for performance. Cache is updated automatically on friendship changes.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Friends list successfully retrieved",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseUserPreviewProfile.class),
							examples = @ExampleObject(
									name = "Friends list",
									value = """
											[
											  {
											    "providerId": "000708.a23bcda95b1445cf83ec40bfb2865e52.1234",
											    "name": "John Doe",
											    "username": "johndoe_traveler",
											    "avatarUrl": "https://storage.example.com/avatars/john.jpg"
											  },
											  {
											    "providerId": "000708.b34cdef12c3456gh89fg50chc3976f63.5678",
											    "name": "Jane Smith",
											    "username": "jane_explorer",
											    "avatarUrl": "https://storage.example.com/avatars/jane.jpg"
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
	@GetMapping("/friends")
	public ResponseEntity<List<ResponseUserPreviewProfile>> getFriendsList(
			@AuthenticationPrincipal Jwt jwt
	) {
		return ResponseEntity.ok().body(
				friendshipService.getFriendsList(jwt.getSubject())
		);
	}
}
