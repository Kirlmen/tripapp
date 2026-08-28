package com.tripapp.backend.chat;

import com.tripapp.backend.shared.dto.ErrorResponseDto;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import com.tripapp.backend.shared.integration.websocket.AuthChannelInterceptor;
import com.tripapp.backend.shared.integration.websocket.JwtHandshakeInterceptor;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Controller for managing chat functionality including REST endpoints and WebSocket message handling.
 * <p>
 * This controller handles:
 * <ul>
 *   <li>Creating or finding existing chatrooms between two users (REST)</li>
 *   <li>Sending real-time messages via WebSocket STOMP protocol</li>
 * </ul>
 * <p>
 * <strong>WebSocket Authentication:</strong> WebSocket connections are authenticated during the HTTP handshake
 * via {@link JwtHandshakeInterceptor}. The authentication principal is stored in session attributes
 * and used for authorization in message handlers.
 * <p>
 * <strong>Note:</strong> {@code @PreAuthorize} doesn't work in WebSocket message handlers because
 * SecurityContext is thread-local and doesn't propagate to the async message handling thread.
 * Authorization is performed manually using the principal from session attributes.
 *
 * @author Volkan Bayrak
 * @see ChatService
 * @see JwtHandshakeInterceptor
 * @see AuthChannelInterceptor
 */
@Controller
@RequiredArgsConstructor
@Validated
@Tag(name = "Chat", description = "Chat API - Endpoints for managing chatrooms and sending messages. " +
		"Real-time messaging is handled via WebSocket STOMP protocol.")
public class ChatController {
	private final ChatService chatService;
	private final ChatMessageMapper mapper;
	private final ChatroomMapper chatroomMapper;
	private final SimpMessagingTemplate messagingTemplate;

	/**
	 * Handles incoming chat messages via WebSocket STOMP protocol.
	 * <p>
	 * Messages sent to {@code /app/chat.sendMessage} are processed and broadcast
	 * to all subscribers of {@code /topic/chatroom.{chatroomId}}.
	 * <p>
	 * <strong>Authorization:</strong> User must have ROLE_USER to send messages.
	 * Authorization is checked manually because {@code @PreAuthorize} doesn't work
	 * in WebSocket handlers due to thread-local SecurityContext limitations.
	 *
	 * @param dto          The message DTO containing chatroom ID and message content
	 * @param sessionAttrs WebSocket session attributes containing the authenticated principal
	 * @throws GeneralException with {@link ErrorCode#CHAT_ACCESS_DENIED} if user lacks ROLE_USER
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_FOUND} if chatroom doesn't exist
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_PARTICIPANT} if user is not in the chatroom
	 */
	@MessageMapping("/chat.sendMessage")
	public void handleMessage(@Valid @Payload RequestChatMessageDto dto,
	                          @Header("simpSessionAttributes") Map<String, Object> sessionAttrs) {
		var principal = (Authentication) sessionAttrs.get("principal");

		if (principal == null || !hasRole(principal, "ROLE_USER")) {
			throw new GeneralException(ErrorCode.CHAT_ACCESS_DENIED);
		}

		String senderId = principal.getName();

		ChatMessage chatMessage = chatService.sendMessage(dto, senderId);
		ResponseChatMessageDto responseChatMessageDto = mapper.toResponseDto(chatMessage);

		// Broadcast message to all subscribers of the chatroom topic
		messagingTemplate.convertAndSend("/topic/chatroom." + chatMessage.getChatroom().getId(),
				responseChatMessageDto);
	}

	/**
	 * Checks if the authenticated user has the specified role.
	 *
	 * @param auth The authentication object containing user authorities
	 * @param role The role to check for (e.g., "ROLE_USER", "ROLE_PREMIUM")
	 * @return true if the user has the specified role, false otherwise
	 */
	private boolean hasRole(Authentication auth, String role) {
		return auth.getAuthorities().stream()
				.anyMatch(a -> a.getAuthority().equals(role));
	}

	// ==================== CHATROOM ENDPOINTS ====================

	@Operation(
			summary = "Get or create a chatroom",
			description = "Retrieves an existing chatroom between two users, or creates a new one if it doesn't exist. " +
					"The user order is normalized internally, so (userA, userB) and (userB, userA) return the same chatroom. " +
					"**Note:** Users cannot create a chatroom with themselves.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Chatroom retrieved or created successfully",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseChatroomDto.class),
							examples = @ExampleObject(
									name = "Chatroom response",
									value = """
											{
											  "id": "550e8400-e29b-41d4-a716-446655440000"
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad request - Cannot create chatroom with yourself",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Self chatroom",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms",
											  "httpStatus": 400,
											  "errorCode": "CHAT_SELF_CHATROOM",
											  "errorMessage": "Cannot create a chatroom with yourself.",
											  "errorTime": "2025-12-06T10:30:00.000000"
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "User not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "User not found",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms",
											  "httpStatus": 404,
											  "errorCode": "USER_NOT_FOUND",
											  "errorMessage": "User not found.",
											  "errorTime": "2025-12-06T10:30:00.000000"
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
					responseCode = "500",
					description = "Internal server error - Chatroom creation failed",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Creation failed",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms",
											  "httpStatus": 500,
											  "errorCode": "CHATROOM_CREATION_FAILED",
											  "errorMessage": "Failed to create chatroom. Please try again.",
											  "errorTime": "2025-12-06T10:30:00.000000"
											}
											"""
							)
					)
			)
	})
	@PostMapping("/api/chatrooms")
	public ResponseEntity<ResponseChatroomDto> getChatroom(@Valid @RequestBody RequestChatroomDto dto) {
		ResponseChatroomDto responseDto = chatroomMapper.toDto(chatService.findOrCreateChatroom(dto));
		return ResponseEntity.ok(responseDto);
	}

	// ==================== MESSAGE ENDPOINTS ====================

	/**
	 * Retrieves the chat history for a specific chatroom with pagination.
	 * <p>
	 * Returns messages in **reverse chronological order (newest first)** for optimal pagination.
	 * **Client must reverse the array** to display messages chronologically (oldest at top, newest at bottom).
	 * <p>
	 * **Pagination Logic:**
	 * - Page 0 contains the most recent messages (e.g., messages 91-100 in a 100-message chat)
	 * - Page 1 contains older messages (e.g., messages 41-90)
	 * - This allows loading recent messages first, then scrolling up for history
	 * <p>
	 * Only participants of the chatroom can access its messages.
	 * Automatically marks messages as read when fetching.
	 *
	 * @param chatroomId The UUID of the chatroom to retrieve messages from
	 * @param jwt        The authenticated user's JWT token
	 * @param page       The page number (0-indexed, default: 0)
	 * @param size       The number of messages per page (default: 50)
	 * @return List of messages ordered from newest to oldest (client should reverse for display)
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_FOUND} if chatroom doesn't exist
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_PARTICIPANT} if user is not in the chatroom
	 */
	@Operation(
			summary = "Get chat history (paginated)",
			description = """
					Retrieves messages for a chatroom in **reverse chronological order (newest first)**.
					
					**Important for iOS/Frontend:** Messages are returned newest-first.
					You must **reverse the array** before displaying to show oldest-at-top, newest-at-bottom.
					
					**Why DESC ordering?**
					- Page 0 loads the most recent messages (what users see when opening a chat)
					- Scrolling up loads older messages (page 1, 2, etc.)
					- This is the standard pattern used by WhatsApp, Telegram, iMessage, etc.
					
					**Example with 100 messages:**
					- Page 0, size 50 → Returns messages 51-100 (newest 50 messages)
					- Page 1, size 50 → Returns messages 1-50 (oldest 50 messages)
					- iOS reverses each page's array before inserting into UI
					
					**Pagination:** Uses `page` and `size` query parameters.
					
					**Performance:** Automatically marks messages as read when fetching.
					Validation happens once, then mark-as-read uses JPA proxies (no extra queries).
					
					**Security:** Only participants of the chatroom can access its messages.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "chatroomId", description = "UUID of the chatroom", required = true,
							example = "550e8400-e29b-41d4-a716-446655440000"),
					@Parameter(name = "page", description = "Page number (0-indexed). Use 0 for first page.",
							example = "0", schema = @Schema(type = "integer", defaultValue = "0", minimum = "0")),
					@Parameter(name = "size", description = "Number of messages per page.",
							example = "50", schema = @Schema(type = "integer", defaultValue = "50", minimum = "1", maximum = "100")),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Messages retrieved successfully",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ResponseChatMessageDto.class),
							examples = {
									@ExampleObject(
											name = "Page 0 - Most recent messages (newest first)",
											description = "Most recent 50 messages in DESC order. iOS must reverse this array for display.",
											value = """
													[
													  {
													    "id": 100,
													    "senderId": "000708.abc123.1234",
													    "content": "See you tomorrow!",
													    "createdAt": "2025-12-06T14:30:00.000000+00:00"
													  },
													  {
													    "id": 99,
													    "senderId": "000708.def456.5678",
													    "content": "Sounds great!",
													    "createdAt": "2025-12-06T14:29:00.000000+00:00"
													  },
													  {
													    "id": 98,
													    "senderId": "000708.abc123.1234",
													    "content": "Let's meet at 3pm",
													    "createdAt": "2025-12-06T14:28:00.000000+00:00"
													  }
													]
													"""
									),
									@ExampleObject(
											name = "Page 1 - Older messages",
											description = "Older messages when scrolling up (page=1, size=50)",
											value = """
													[
													  {
													    "id": 50,
													    "senderId": "000708.abc123.1234",
													    "content": "Message 50",
													    "createdAt": "2025-12-06T11:00:00.000000+00:00"
													  },
													  {
													    "id": 49,
													    "senderId": "000708.def456.5678",
													    "content": "Message 49",
													    "createdAt": "2025-12-06T10:59:00.000000+00:00"
													  }
													]
													"""
									),
									@ExampleObject(
											name = "Empty chat history",
											description = "No messages in chatroom yet",
											value = "[]"
									)
							}
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid pagination parameters",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(
											name = "Invalid page number",
											value = """
													{
													  "apiPath": "uri=/api/chatrooms/550e8400-e29b-41d4-a716-446655440000/messages?page=-1",
													  "httpStatus": 400,
													  "errorCode": "VALIDATION_FAILED",
													  "errorMessage": "Validation failed.",
													  "errorTime": "2025-12-11T10:30:00.000000"
													}
													"""
									),
									@ExampleObject(
											name = "Invalid size",
											value = """
													{
													  "apiPath": "uri=/api/chatrooms/550e8400-e29b-41d4-a716-446655440000/messages?size=0",
													  "httpStatus": 400,
													  "errorCode": "VALIDATION_FAILED",
													  "errorMessage": "Validation failed.",
													  "errorTime": "2025-12-11T10:30:00.000000"
													}
													"""
									)
							}
					)
			),
			@ApiResponse(
					responseCode = "403",
					description = "Forbidden - User is not a participant of this chatroom",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Not participant",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms/550e8400-e29b-41d4-a716-446655440000/messages",
											  "httpStatus": 403,
											  "errorCode": "CHATROOM_NOT_PARTICIPANT",
											  "errorMessage": "You are not a participant of this chatroom.",
											  "errorTime": "2025-12-11T10:30:00.000000"
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Chatroom not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Chatroom not found",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms/550e8400-e29b-41d4-a716-446655440000/messages",
											  "httpStatus": 404,
											  "errorCode": "CHATROOM_NOT_FOUND",
											  "errorMessage": "Chatroom not found.",
											  "errorTime": "2025-12-11T10:30:00.000000"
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
	@GetMapping("/api/chatrooms/{chatroomId}/messages")
	public ResponseEntity<List<ResponseChatMessageDto>> getChatHistory(
			@PathVariable UUID chatroomId,
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "50") int size) {

		Page<ChatMessage> messagesPage = chatService.getMessagesByChatroomSecurePaginated(
				chatroomId,
				jwt.getSubject(),
				PageRequest.of(page, size)
		);

		List<ResponseChatMessageDto> response = messagesPage.getContent().stream()
				.map(mapper::toResponseDto)
				.toList();

		return ResponseEntity.ok(response);
	}

	/**
	 * Retrieves the user's chat inbox with all their chatrooms and metadata, with pagination support.
	 * <p>
	 * Returns a list of chatrooms ordered by most recent activity (last message timestamp).
	 * Each item includes the other participant's profile, unread message count, and last message preview.
	 * Supports pagination for better performance with many chatrooms.
	 *
	 * @param jwt  The authenticated user's JWT token
	 * @param page The page number (0-indexed, default: 0)
	 * @param size The number of chatrooms per page (default: 20)
	 * @return List of inbox items sorted by most recent activity (empty list if user has no chatrooms)
	 */
	@Operation(
			summary = "Get chat inbox (with pagination)",
			description = """
					Retrieves all chatrooms for the authenticated user with metadata.
					
					**Metadata includes:**
					- Other participant's profile (name, username, avatar)
					- Unread message count
					- Last message preview (null if no messages yet)
					- Last activity timestamp
					
					**Sorting:** Results are sorted by most recent activity (newest first).
					
					**Pagination:** Supports optional pagination via `page` and `size` query parameters.
					- Default (page=0, size=20): Returns first 20 chatrooms
					- Empty chatrooms (no messages yet) are included with `lastMessage: null`
					
					**Performance:** Efficient query with JOIN FETCH to minimize database round-trips.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "page", description = "Page number (0-indexed). Use 0 for first page.",
							example = "0", schema = @Schema(type = "integer", defaultValue = "0", minimum = "0")),
					@Parameter(name = "size", description = "Number of chatrooms per page.",
							example = "20", schema = @Schema(type = "integer", defaultValue = "20", minimum = "1", maximum = "100")),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Inbox retrieved successfully (may be empty list)",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = InboxItemDto.class),
							examples = {
									@ExampleObject(
											name = "Active inbox (page 0)",
											description = "First page of inbox with active conversations",
											value = """
													[
													  {
													    "previewProfile": {
													      "providerId": "000708.abc123.1234",
													      "name": "John Doe",
													      "username": "johndoe_traveler",
													      "avatarUrl": "https://example.com/avatar.jpg"
													    },
													    "unreadMessageCount": 3,
													    "lastMessage": "See you there!",
													    "lastMessageTime": "2025-12-11T14:30:00.000000+00:00"
													  },
													  {
													    "previewProfile": {
													      "providerId": "000708.def456.5678",
													      "name": "Jane Smith",
													      "username": "janesmith_explorer",
													      "avatarUrl": "https://example.com/avatar2.jpg"
													    },
													    "unreadMessageCount": 0,
													    "lastMessage": "Thanks!",
													    "lastMessageTime": "2025-12-10T18:20:00.000000+00:00"
													  },
													  {
													    "previewProfile": {
													      "providerId": "000708.ghi789.9012",
													      "name": "Alex Johnson",
													      "username": "alex_wanderer",
													      "avatarUrl": "https://example.com/avatar3.jpg"
													    },
													    "unreadMessageCount": 15,
													    "lastMessage": "Can't wait to meet!",
													    "lastMessageTime": "2025-12-09T22:15:00.000000+00:00"
													  }
													]
													"""
									),
									@ExampleObject(
											name = "Empty inbox (new user)",
											description = "User has no chatrooms yet",
											value = "[]"
									),
									@ExampleObject(
											name = "Chatroom with no messages",
											description = "Recently created chatroom with no messages exchanged",
											value = """
													[
													  {
													    "previewProfile": {
													      "providerId": "000708.xyz789.9999",
													      "name": "New Contact",
													      "username": "newuser_2025",
													      "avatarUrl": null
													    },
													    "unreadMessageCount": 0,
													    "lastMessage": null,
													    "lastMessageTime": "2025-12-11T09:15:00.000000+00:00"
													  }
													]
													"""
									),
									@ExampleObject(
											name = "Mixed inbox",
											description = "Combination of read, unread, and empty chatrooms",
											value = """
													[
													  {
													    "previewProfile": {
													      "providerId": "000708.aaa111.1111",
													      "name": "Active User",
													      "username": "active_traveler",
													      "avatarUrl": "https://example.com/active.jpg"
													    },
													    "unreadMessageCount": 5,
													    "lastMessage": "Let's go!",
													    "lastMessageTime": "2025-12-11T16:45:00.000000+00:00"
													  },
													  {
													    "previewProfile": {
													      "providerId": "000708.bbb222.2222",
													      "name": "Old Friend",
													      "username": "old_friend",
													      "avatarUrl": "https://example.com/friend.jpg"
													    },
													    "unreadMessageCount": 0,
													    "lastMessage": "Talk soon",
													    "lastMessageTime": "2025-11-20T10:00:00.000000+00:00"
													  },
													  {
													    "previewProfile": {
													      "providerId": "000708.ccc333.3333",
													      "name": "New Match",
													      "username": "new_match_2025",
													      "avatarUrl": null
													    },
													    "unreadMessageCount": 0,
													    "lastMessage": null,
													    "lastMessageTime": "2025-12-11T08:30:00.000000+00:00"
													  }
													]
													"""
									)
							}
					)
			),
			@ApiResponse(
					responseCode = "400",
					description = "Bad Request - Invalid pagination parameters",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = {
									@ExampleObject(
											name = "Negative page number",
											value = """
													{
													  "apiPath": "uri=/api/chatrooms?page=-1",
													  "httpStatus": 400,
													  "errorCode": "VALIDATION_FAILED",
													  "errorMessage": "Validation failed.",
													  "errorTime": "2025-12-11T10:30:00.000000",
													  "fieldErrors": [
													    {
													      "field": "page",
													      "rejectedValue": "-1",
													      "message": "must be greater than or equal to 0"
													    }
													  ]
													}
													"""
									),
									@ExampleObject(
											name = "Invalid size (too large)",
											value = """
													{
													  "apiPath": "uri=/api/chatrooms?size=200",
													  "httpStatus": 400,
													  "errorCode": "VALIDATION_FAILED",
													  "errorMessage": "Validation failed.",
													  "errorTime": "2025-12-11T10:30:00.000000",
													  "fieldErrors": [
													    {
													      "field": "size",
													      "rejectedValue": "200",
													      "message": "must be less than or equal to 100"
													    }
													  ]
													}
													"""
									),
									@ExampleObject(
											name = "Invalid size (zero or negative)",
											value = """
													{
													  "apiPath": "uri=/api/chatrooms?size=0",
													  "httpStatus": 400,
													  "errorCode": "VALIDATION_FAILED",
													  "errorMessage": "Validation failed.",
													  "errorTime": "2025-12-11T10:30:00.000000",
													  "fieldErrors": [
													    {
													      "field": "size",
													      "rejectedValue": "0",
													      "message": "must be greater than or equal to 1"
													    }
													  ]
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
	@GetMapping("/api/chatrooms")
	public ResponseEntity<List<InboxItemDto>> getInbox(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "30") int size) {

		Page<InboxItemDto> inboxPage = chatService.getInboxPaginated(
				jwt.getSubject(),
				PageRequest.of(page, size)
		);
		return ResponseEntity.ok(inboxPage.getContent());

	}

	/**
	 * Marks all messages in a chatroom as read for the authenticated user.
	 * <p>
	 * Updates the user's last read timestamp for this chatroom to the current time.
	 * This is used to track which messages are unread.
	 * <p>
	 * <strong>Performance Note:</strong> This endpoint does NOT validate chatroom existence or access.
	 * It assumes the frontend sends a valid chatroom UUID that the user already has access to.
	 * If an invalid UUID is sent, it will fail at the database level.
	 *
	 * @param uuid The UUID of the chatroom to mark as read
	 * @param jwt  The authenticated user's JWT token
	 * @return The updated chatroom metadata
	 */
	@Operation(
			summary = "Mark chatroom as read",
			description = "Marks all messages in a chatroom as read by updating the user's last read timestamp. " +
					"This is typically called when the user opens a chatroom. " +
					"**Performance:** This endpoint does NOT validate access. Frontend must send valid chatroom UUID.",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "uuid", description = "UUID of the chatroom to mark as read", required = true,
							example = "550e8400-e29b-41d4-a716-446655440000"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200",
					description = "Chatroom marked as read successfully",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ChatroomUserMetadata.class),
							examples = @ExampleObject(
									name = "Mark read response",
									value = """
											{
											  "id": 123,
											  "chatroomId": "550e8400-e29b-41d4-a716-446655440000",
											  "userId": "000708.abc123.1234",
											  "lastReadAt": "2025-12-11T15:45:30.123456Z"
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "500",
					description = "Internal server error - Invalid UUID or database constraint violation",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Invalid UUID",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms/invalid-uuid/mark-read",
											  "httpStatus": 500,
											  "errorCode": "INTERNAL_ERROR",
											  "errorMessage": "error.internal",
											  "errorTime": "2025-12-11T15:45:30.123456"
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
	@PostMapping("/api/chatrooms/{uuid}/mark-read")
	public ResponseEntity<ChatroomUserMetadata> markMessagesAsRead(@PathVariable UUID uuid,
	                                                               @AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok(chatService.markChatroomAsRead(uuid, jwt.getSubject()));
	}

	/**
	 * Deletes a chat from the user's inbox (soft delete - "Delete for Me").
	 * <p>
	 * Implements WhatsApp-like deletion behavior:
	 * <ul>
	 * <li>Hides the chatroom from the user's inbox</li>
	 * <li>Removes chat history for this user only</li>
	 * <li>Other participant's chat remains intact</li>
	 * <li>If either user sends a new message, chat reappears with no history for the deleter</li>
	 * </ul>
	 *
	 * @param chatroomId The UUID of the chatroom to delete
	 * @param jwt        The authenticated user's JWT token
	 * @return 204 No Content on successful deletion
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_FOUND} if chatroom doesn't exist
	 * @throws GeneralException with {@link ErrorCode#CHATROOM_NOT_PARTICIPANT} if user is not in the chatroom
	 */
	@Operation(
			summary = "Delete chat from inbox",
			description = """
					Deletes the chat from the authenticated user's inbox (soft delete).
					
					**Behavior:**
					- Only affects the requesting user - other participant's chat remains unchanged
					- Chat disappears from inbox
					- Chat history is hidden for this user
					- If either user sends a new message, chat reappears with no old history for the deleter
					
					**Similar to:** WhatsApp's "Delete Chat" (not "Delete for Everyone")
					
					**Note:** This does not unmatch users or delete the chatroom permanently.
					""",
			security = @SecurityRequirement(name = "bearerAuth"),
			parameters = {
					@Parameter(name = "chatroomId", description = "UUID of the chatroom to delete", required = true,
							example = "550e8400-e29b-41d4-a716-446655440000"),
					@Parameter(ref = "#/components/parameters/Accept-Language")
			}
	)
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "204",
					description = "Chat deleted successfully from user's inbox"
			),
			@ApiResponse(
					responseCode = "403",
					description = "Forbidden - User is not a participant of this chatroom",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Not participant",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms/550e8400-e29b-41d4-a716-446655440000",
											  "httpStatus": 403,
											  "errorCode": "CHATROOM_NOT_PARTICIPANT",
											  "errorMessage": "You are not a participant of this chatroom.",
											  "errorTime": "2025-12-16T10:30:00.000000"
											}
											"""
							)
					)
			),
			@ApiResponse(
					responseCode = "404",
					description = "Chatroom not found",
					content = @Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = ErrorResponseDto.class),
							examples = @ExampleObject(
									name = "Chatroom not found",
									value = """
											{
											  "apiPath": "uri=/api/chatrooms/550e8400-e29b-41d4-a716-446655440000",
											  "httpStatus": 404,
											  "errorCode": "CHATROOM_NOT_FOUND",
											  "errorMessage": "Chatroom not found.",
											  "errorTime": "2025-12-16T10:30:00.000000"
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
	@PostMapping("/api/chatrooms/{chatroomId}/delete")
	public ResponseEntity<Void> deleteChat(@PathVariable UUID chatroomId,
	                                       @AuthenticationPrincipal Jwt jwt) {
		chatService.deleteChat(jwt.getSubject(), chatroomId);
		return ResponseEntity.noContent().build();
	}
}
