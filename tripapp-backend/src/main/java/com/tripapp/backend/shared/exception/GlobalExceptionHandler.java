package com.tripapp.backend.shared.exception;

import com.tripapp.backend.shared.dto.ErrorResponseDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Global handler controller advice. Handles every exception in the server.
 * All the exceptions are getting localized from here.
 * <p>
 *     Handles three exceptions. {@linkplain GeneralException} is the super class of all custom exceptions
 * </p>
 * <p>
 *     {@linkplain Exception} and {@linkplain MethodArgumentNotValidException} handlers are for rest of the unspecified exceptions
 *     or validation errors.
 * </p>
 * @author Volkan Bayrak
 * @see GeneralException
 */
@ControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private final MessageSource messageSource;

	@ExceptionHandler(GeneralException.class)
	public ResponseEntity<ErrorResponseDto> handleApiException(GeneralException ex, WebRequest request) {
		ErrorCode code = ex.getErrorCode();

		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				ex.getArgs(),
				LocaleContextHolder.getLocale()
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		return ResponseEntity.status(code.getStatus()).body(body);
	}

	/**
	 * Handles database constraint violations (e.g., unique constraint, foreign key violations).
	 * This is typically thrown when trying to save/update data that violates database constraints.
	 *
	 * @param ex The DataIntegrityViolationException thrown by Spring Data JPA
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 409 CONFLICT status
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponseDto> handleDataIntegrityViolation(
			DataIntegrityViolationException ex, WebRequest request, Locale locale) {

		log.error("Database constraint violation: {}", ex.getMessage(), ex);

		ErrorCode code = ErrorCode.DATABASE_CONSTRAINT_VIOLATION;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		return ResponseEntity.status(code.getStatus()).body(body);
	}

	/**
	 * Handles database connection/timeout errors.
	 * This is thrown when the database is unreachable or queries time out.
	 *
	 * @param ex The QueryTimeoutException thrown by Spring Data JPA
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 503 SERVICE_UNAVAILABLE status
	 */
	@ExceptionHandler(QueryTimeoutException.class)
	public ResponseEntity<ErrorResponseDto> handleQueryTimeout(
			QueryTimeoutException ex, WebRequest request, Locale locale) {

		log.error("Database query timeout: {}", ex.getMessage(), ex);

		ErrorCode code = ErrorCode.DATABASE_CONNECTION_ERROR;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		return ResponseEntity.status(code.getStatus()).body(body);
	}

	/**
	 * Handles general database access errors that aren't covered by more specific handlers.
	 * This is a catch-all for other Spring Data exceptions like pessimistic locking failures,
	 * data retrieval failures, etc.
	 *
	 * @param ex The DataAccessException thrown by Spring Data JPA
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 500 INTERNAL_SERVER_ERROR status
	 */
	@ExceptionHandler(DataAccessException.class)
	public ResponseEntity<ErrorResponseDto> handleDataAccessException(
			DataAccessException ex, WebRequest request, Locale locale) {

		log.error("Database access error: {}", ex.getMessage(), ex);

		ErrorCode code = ErrorCode.DATABASE_ERROR;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		return ResponseEntity.status(code.getStatus()).body(body);
	}

	/**
	 * Handles ConstraintViolationException thrown by @Validated on method parameters,
	 * @PathVariable, @RequestParam, etc.
	 * This is different from MethodArgumentNotValidException which handles @Valid on @RequestBody.
	 *
	 * @param ex The ConstraintViolationException containing validation errors
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 400 BAD_REQUEST status and field-level errors
	 */
	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponseDto> handleConstraintViolation(
			ConstraintViolationException ex, WebRequest request, Locale locale) {

		log.warn("Constraint violation: {}", ex.getMessage());

		// Extract field-level validation errors
		List<ValidationErrors> validationErrors = ex.getConstraintViolations().stream()
				.map(violation -> {
					String fieldName = getFieldName(violation);
					Object rejectedValue = violation.getInvalidValue();
					String message = violation.getMessage();

					return new ValidationErrors(
							fieldName,
							rejectedValue,
							message
					);
				})
				.toList();

		ErrorCode code = ErrorCode.VALIDATION_FAILED;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now(),
				validationErrors
		);

		return ResponseEntity.status(code.getStatus()).body(body);
	}

	/**
	 * Handles MethodArgumentTypeMismatchException - when path variable or request param
	 * cannot be converted to the expected type (e.g., "abc" when Integer expected).
	 *
	 * @param ex The MethodArgumentTypeMismatchException
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 400 BAD_REQUEST status
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponseDto> handleTypeMismatch(
			MethodArgumentTypeMismatchException ex, WebRequest request, Locale locale) {

		log.warn("Type mismatch: parameter '{}' with value '{}' could not be converted to type '{}'",
				ex.getName(), ex.getValue(), ex.getRequiredType());

		String fieldName = ex.getName();
		Object rejectedValue = ex.getValue();
		String expectedType = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown";
		String message = String.format("Invalid value for parameter '%s'. Expected type: %s", fieldName, expectedType);

		ValidationErrors validationError = new ValidationErrors(fieldName, rejectedValue, message);

		ErrorCode code = ErrorCode.VALIDATION_FAILED;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				HttpStatus.BAD_REQUEST.value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now(),
				List.of(validationError)
		);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
	}



	/**
	 * Handles UnsupportedMediaTypeStatusException - when content type is not supported.
	 * This is thrown by R2Service when invalid file type is uploaded.
	 *
	 * @param ex The UnsupportedMediaTypeStatusException
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 415 UNSUPPORTED_MEDIA_TYPE status
	 */
	@ExceptionHandler(UnsupportedMediaTypeStatusException.class)
	public ResponseEntity<ErrorResponseDto> handleUnsupportedMediaType(
			UnsupportedMediaTypeStatusException ex, WebRequest request, Locale locale) {

		log.warn("Unsupported media type: {}", ex.getMessage());

		ValidationErrors validationError = new ValidationErrors(
				"contentType",
				null,
				ex.getReason() != null ? ex.getReason() : "Unsupported media type"
		);

		ErrorCode code = ErrorCode.VALIDATION_FAILED;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now(),
				List.of(validationError)
		);

		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(body);
	}



	/**
	 * Handles AccessDeniedException - when user doesn't have permission to access resource.
	 * This is thrown by Spring Security.
	 *
	 * @param ex The AccessDeniedException
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 403 FORBIDDEN status
	 */
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorResponseDto> handleAccessDenied(
			AccessDeniedException ex, WebRequest request, Locale locale) {

		log.warn("Access denied: {}", ex.getMessage());

		ErrorCode code = ErrorCode.BAD_REQUEST;
		String localizedMessage = "Access denied. You don't have permission to access this resource.";

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				HttpStatus.FORBIDDEN.value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
	}



	/**
	 * Handles IllegalArgumentException - when illegal arguments are passed to methods.
	 * This is used in various places (e.g., R2Service).
	 *
	 * @param ex The IllegalArgumentException
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 400 BAD_REQUEST status
	 */
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ErrorResponseDto> handleIllegalArgument(
			IllegalArgumentException ex, WebRequest request, Locale locale) {

		log.warn("Illegal argument: {}", ex.getMessage());

		ErrorCode code = ErrorCode.VALIDATION_FAILED;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ValidationErrors validationError = new ValidationErrors(
				"argument",
				null,
				ex.getMessage() != null ? ex.getMessage() : "Invalid argument"
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				HttpStatus.BAD_REQUEST.value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now(),
				List.of(validationError)
		);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
	}

	/**
	 * Handles IllegalStateException - when method is invoked at illegal or inappropriate time.
	 *
	 * @param ex The IllegalStateException
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 400 BAD_REQUEST status
	 */
	@ExceptionHandler(IllegalStateException.class)
	public ResponseEntity<ErrorResponseDto> handleIllegalState(
			IllegalStateException ex, WebRequest request, Locale locale) {

		log.warn("Illegal state: {}", ex.getMessage());

		ErrorCode code = ErrorCode.BAD_REQUEST;
		String localizedMessage = ex.getMessage() != null ? ex.getMessage() : "Invalid operation state";

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				HttpStatus.BAD_REQUEST.value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
	}

	/**
	 * Extracts the field name from a ConstraintViolation.
	 * For path variables like "sendFriendRequest.id", extracts "id".
	 * For simple fields, returns the field name as-is.
	 *
	 * @param violation The constraint violation
	 * @return The field name
	 */
	private String getFieldName(ConstraintViolation<?> violation) {
		String propertyPath = violation.getPropertyPath().toString();

		// For method parameters like "sendFriendRequest.id", extract just "id"
		if (propertyPath.contains(".")) {
			String[] parts = propertyPath.split("\\.");
			return parts[parts.length - 1]; // Return last part (the actual field name)
		}

		return propertyPath;
	}

	/**
	 * Handles all other unexpected exceptions that don't have specific handlers.
	 * This is the catch-all fallback handler for TRUE server errors (bugs).
	 * Only NullPointerException, unhandled RuntimeException, etc. should reach here.
	 *
	 * @param ex The unexpected exception
	 * @param request WebRequest context
	 * @param locale Current locale for message localization
	 * @return ResponseEntity with 500 INTERNAL_SERVER_ERROR status
	 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponseDto> handleUnexpected(Exception ex, WebRequest request, Locale locale) {
		// Log full stack trace for true server errors
		log.error("Unexpected server error [{}]: {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);

		ErrorCode code = ErrorCode.INTERNAL_ERROR;
		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		return ResponseEntity.status(code.getStatus()).body(body);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
			MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		    List<FieldError> fieldErrors = ex.getBindingResult().getFieldErrors();
			Locale locale = LocaleContextHolder.getLocale();

			List<ValidationErrors> validationErrors = fieldErrors.stream()
					.map(fe -> {
						String resolvedMsg;
						try{
							resolvedMsg = messageSource.getMessage(fe, locale);
						}catch (Exception e){
							resolvedMsg = fe.getDefaultMessage();
						}
						return new ValidationErrors(
								fe.getField(),
								fe.getRejectedValue(),
								resolvedMsg
						);
					})
					.toList();


		ErrorCode code = ErrorCode.VALIDATION_FAILED;

		String localizedMessage = messageSource.getMessage(
				code.getMessageKey(),
				null,
				locale
		);

		ErrorResponseDto body = new ErrorResponseDto(
				request.getDescription(false),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				LocalDateTime.now(),
				validationErrors
		);
			return ResponseEntity.status(code.getStatus()).headers(headers).body(body);

	}

}
