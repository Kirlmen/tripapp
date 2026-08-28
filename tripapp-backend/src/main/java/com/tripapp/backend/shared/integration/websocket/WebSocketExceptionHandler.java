package com.tripapp.backend.shared.integration.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.web.bind.annotation.ControllerAdvice;

/**
 * Global exception handler for WebSocket STOMP messages.
 * Catches exceptions thrown during message processing and logs them.
 */
@ControllerAdvice
@Slf4j
public class WebSocketExceptionHandler {

	/**
	 * Catches all exceptions during WebSocket message handling.
	 * Logs detailed error information for debugging.
	 */
	@MessageExceptionHandler
	@SendToUser("/queue/errors")
	public String handleException(Exception exception, Message<?> message) {
		log.error("🔥 WebSocket message processing error | Exception: {} | Message: {} | Payload: {}",
				exception.getClass().getSimpleName(),
				exception.getMessage(),
				message.getPayload(),
				exception);

		return "Error processing message: " + exception.getMessage();
	}

	/**
	 * Specifically handles message delivery exceptions (e.g., user not found, destination unreachable).
	 */
	@MessageExceptionHandler(MessageDeliveryException.class)
	public void handleMessageDeliveryException(MessageDeliveryException exception) {
		log.error("🔥 WebSocket message delivery failed | Reason: {} | Destination: {}",
				exception.getMessage(),
				exception.getFailedMessage() != null ? exception.getFailedMessage().getHeaders() : "unknown",
				exception);
	}

	/**
	 * Catches illegal argument exceptions (e.g., invalid destination format).
	 */
	@MessageExceptionHandler(IllegalArgumentException.class)
	public String handleIllegalArgumentException(IllegalArgumentException exception) {
		log.error("🔥 WebSocket illegal argument | Reason: {}", exception.getMessage(), exception);
		return "Invalid request: " + exception.getMessage();
	}
}

