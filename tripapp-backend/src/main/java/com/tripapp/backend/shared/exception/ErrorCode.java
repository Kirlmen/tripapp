package com.tripapp.backend.shared.exception;

import com.tripapp.backend.shared.dto.ErrorResponseDto;
import org.springframework.http.HttpStatus;

/**
 * Class is for translating the ErrorCode thrown by the business method to a {@code i18n} code and turns into a message.
 * <p> This class produces ErrorCode and Message for {@linkplain ErrorResponseDto}, which is the main JSON Body
 * for all the errors.
 * <p>
 *    {@code errorCode} is used for native device's automated actions.
 * </p>
 * @author Volkan Bayrak
 * @see GeneralException
 * @see GlobalExceptionHandler
 */
public enum ErrorCode {
	//<--Security layer-->
	CUSTOM_HEADER_ERROR(HttpStatus.UNAUTHORIZED, "error.security.custom_header_error"),
	INVALID_APP_VERSION(HttpStatus.UPGRADE_REQUIRED, "error.security.invalid_app_version"),
	ACCESS_TOKEN_REQUIRED(HttpStatus.UNAUTHORIZED, "error.security.access_token_required"),
	AUTHENTICATION_EXCEPTION(HttpStatus.UNAUTHORIZED, "error.security.authentication_exception"),
	//<--Register/Login-->
	ONBOARDING_FAILED(HttpStatus.BAD_REQUEST, "error.register.onboarding_failed"),
	EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "error.register.email_exists"),
	USER_REGISTER_FAILED(HttpStatus.BAD_REQUEST, "error.register.user_register_failed"),
	USER_NOT_FOUND(HttpStatus.NOT_FOUND, "error.register.user_not_found"),
	//<--Token Related-->
	ACCESS_TOKEN_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.token.access_token_generation_failed"),
	ACCESS_TOKEN_AUTHORITY_NULL(HttpStatus.INTERNAL_SERVER_ERROR, "error.token.access_token_authority_null"),
	ACCESS_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "error.token.access_token_invalid"),
	ACCESS_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "error.token.access_token_expired"),
	ACCESS_TOKEN_PAYLOAD_INVALID(HttpStatus.UNAUTHORIZED, "error.token.access_token_payload_invalid"),
	REFRESH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "error.token.refresh_token_expired"),
	REFRESH_TOKEN_GENERATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.token.refresh_token_generation_failed"),
	REFRESH_TOKEN_REVOKED(HttpStatus.FORBIDDEN, "error.token.refresh_token_revoked"),
	REFRESH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "error.token.refresh_token_invalid"),
	REFRESH_TOKEN_REPLAY(HttpStatus.CONFLICT, "error.token.refresh_token_replay"),
	//<--Provider related-->
	IDTOKEN_VALIDATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.provider.idtoken_validation_failed"),
	AUTH_PROVIDER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "error.provider.auth_provider_failed"),
	AUTH_PROVIDER_EXCHANGE(HttpStatus.INTERNAL_SERVER_ERROR, "error.provider.auth_provider_exchange"),
	IDTOKEN_DECODING_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.provider.idtoken_decoding_failed"),
	IDTOKEN_NULL(HttpStatus.INTERNAL_SERVER_ERROR, "error.provider.idtoken_null"),
	APPLE_IDTOKEN_EXTRACTION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.provider.apple_idtoken_extract_fail"),

	//<--Domain Exceptions-->
	RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "error.domain.resource_not_found"),
	VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "error.domain.validation_failed"),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal"),
	ENTITY_DELETE_FAILED(HttpStatus.BAD_REQUEST, "error.domain.entity_delete_failed"),
	BAD_REQUEST(HttpStatus.BAD_REQUEST, "error.domain.bad_request"),

	//<--Database Exceptions-->
	DATABASE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "error.database.general_error"),
	DATABASE_CONSTRAINT_VIOLATION(HttpStatus.CONFLICT, "error.database.constraint_violation"),
	DATABASE_CONNECTION_ERROR(HttpStatus.SERVICE_UNAVAILABLE, "error.database.connection_error"),

	//<--Trips Feature-->
	TRIP_CRUD_EXCEPTION(HttpStatus.INTERNAL_SERVER_ERROR,"error.trips.crud_exception"),
	//<--Profile Feature-->
	AVATAR_UPLOAD_FAILED(HttpStatus.BAD_GATEWAY, "error.profile.avatar_upload_failed"),

	//<--Friendship/Social Feature-->
	FRIENDSHIP_NOT_FOUND(HttpStatus.NOT_FOUND, "error.friendship.not_found"),
	FRIENDSHIP_ALREADY_EXISTS(HttpStatus.CONFLICT, "error.friendship.already_exists"),
	FRIENDSHIP_ALREADY_PENDING(HttpStatus.CONFLICT, "error.friendship.already_pending"),
	FRIENDSHIP_INVALID_STATUS(HttpStatus.BAD_REQUEST, "error.friendship.invalid_status"),
	FRIENDSHIP_BLOCKED_BY_USER(HttpStatus.FORBIDDEN, "error.friendship.blocked_by_user"),
	FRIENDSHIP_SELF_REQUEST(HttpStatus.BAD_REQUEST, "error.friendship.self_request"),
	FRIENDSHIP_NO_PENDING_REQUEST(HttpStatus.NOT_FOUND, "error.friendship.no_pending_request"),
	FRIENDSHIP_NOT_FRIENDS(HttpStatus.BAD_REQUEST, "error.friendship.not_friends"),
	FRIENDSHIP_CANNOT_ACCEPT(HttpStatus.BAD_REQUEST, "error.friendship.cannot_accept"),
	FRIENDSHIP_CANNOT_REJECT(HttpStatus.BAD_REQUEST, "error.friendship.cannot_reject"),
	FRIENDSHIP_CANNOT_CANCEL(HttpStatus.BAD_REQUEST, "error.friendship.cannot_cancel"),
	FRIENDSHIP_NOT_BLOCKED(HttpStatus.BAD_REQUEST, "error.friendship.not_blocked"),

	//<--Users Feature-->
	USER_LANGUAGE_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.language_delete_failed"),
	USER_LANGUAGE_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.language_update_failed"),
	USER_STYLE_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.style_update_failed"),
	USER_STYLE_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.style_delete_failed"),
	USER_INTEREST_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.interest_update_failed"),
	USER_INTEREST_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.interest_delete_failed"),
	USER_SOCIALS_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.socials_update_failed"),
	USER_SOCIALS_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.socials_delete_failed"),
	USER_AVATAR_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.users.avatar_delete_failed"),

	//<--Profile Feature (Extended)-->
	PROFILE_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.profile.update_failed"),
	PROFILE_BLOCKED_RELATIONSHIP(HttpStatus.FORBIDDEN, "error.profile.blocked_relationship"),
	VISITED_COUNTRIES_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.profile.visited_countries_update_failed"),
	AVATAR_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.profile.avatar_delete_failed"),
	AVATAR_VERIFICATION_FAILED(HttpStatus.BAD_REQUEST, "error.profile.avatar_verification_failed"),
	AVATAR_NOT_FOUND(HttpStatus.NOT_FOUND, "error.profile.avatar_not_found"),

	//<--Trips Feature (Extended)-->
	TRIP_NOT_FOUND(HttpStatus.NOT_FOUND, "error.trips.not_found"),
	TRIP_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.trips.update_failed"),
	TRIP_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.trips.delete_failed"),
	TRIP_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.trips.save_failed"),
	TRIP_STYLE_NOT_FOUND(HttpStatus.NOT_FOUND, "error.trips.style_not_found"),
	TRIP_STYLE_ASSIGNMENT_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.trips.style_assignment_failed"),

	//<--Matching Feature-->
	MATCHING_NO_RESULTS(HttpStatus.NOT_FOUND, "error.matching.no_results"),
	MATCHING_INVALID_CRITERIA(HttpStatus.BAD_REQUEST, "error.matching.invalid_criteria"),

	//<--Token Feature (Extended)-->
	TOKEN_SECRET_NOT_CONFIGURED(HttpStatus.INTERNAL_SERVER_ERROR, "error.token.secret_not_configured"),
	TOKEN_APPLE_SECRET_NOT_CONFIGURED(HttpStatus.INTERNAL_SERVER_ERROR, "error.token.apple_secret_not_configured"),

	//<--Storage/R2 Feature-->
	STORAGE_FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "error.storage.file_not_found"),
	STORAGE_INVALID_URL(HttpStatus.BAD_REQUEST, "error.storage.invalid_url"),
	STORAGE_INVALID_EXTENSION(HttpStatus.BAD_REQUEST, "error.storage.invalid_extension"),
	STORAGE_UPLOAD_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.storage.upload_failed"),
	STORAGE_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.storage.delete_failed"),
	STORAGE_VERIFICATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.storage.verification_failed"),
	STORAGE_OBJECT_KEY_INVALID(HttpStatus.BAD_REQUEST, "error.storage.object_key_invalid"),

	//<--Chat Feature-->
	CHATROOM_NOT_FOUND(HttpStatus.NOT_FOUND, "error.chat.chatroom_not_found"),
	CHATROOM_NOT_PARTICIPANT(HttpStatus.FORBIDDEN, "error.chat.not_participant"),
	CHATROOM_CREATION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.chat.creation_failed"),
	CHAT_MESSAGE_EMPTY(HttpStatus.BAD_REQUEST, "error.chat.message_empty"),
	CHAT_MESSAGE_TOO_LONG(HttpStatus.BAD_REQUEST, "error.chat.message_too_long"),
	CHAT_SEND_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.chat.send_failed"),
	CHAT_WEBSOCKET_AUTH_FAILED(HttpStatus.UNAUTHORIZED, "error.chat.websocket_auth_failed"),
	CHAT_ACCESS_DENIED(HttpStatus.FORBIDDEN, "error.chat.access_denied"),
	CHAT_SELF_CHATROOM(HttpStatus.BAD_REQUEST, "error.chat.self_chatroom"),
	CHAT_DELETE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.chat.delete_failed"),

	//<--Location Feature-->
	LOCATION_UPDATE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "error.location.update_failed"),
	LOCATION_INVALID_COORDINATES(HttpStatus.BAD_REQUEST, "error.location.invalid_coordinates"),
	LOCATION_INVALID_RADIUS(HttpStatus.BAD_REQUEST, "error.location.invalid_radius");

	private final HttpStatus status;
	private final String messageKey;

	ErrorCode(HttpStatus status, String messageKey) {
		this.status = status;
		this.messageKey = messageKey;
	}

	public String getCode() {
		return name();
	}
	public HttpStatus getStatus() {
		return status;
	}
	public String getMessageKey() {
		return messageKey;
	}

	public GeneralException withArgs(Object... args) {
		return new GeneralException(this, args);
	}
}
