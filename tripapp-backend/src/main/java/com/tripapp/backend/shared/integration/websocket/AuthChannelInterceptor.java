package com.tripapp.backend.shared.integration.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Intercepts inbound WebSocket messages and sets the Authentication
 * from session attributes into the SecurityContext.
 *
 * This bridges the gap between the HTTP handshake (where JWT is validated)
 * and the STOMP message handling (where @PreAuthorize needs authentication).
 */
@Component
@Slf4j
public class AuthChannelInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null) {
            var sessionAttributes = accessor.getSessionAttributes();
            if (sessionAttributes != null) {
                Authentication auth = (Authentication) sessionAttributes.get("principal");
                if (auth != null) {
                    // Set user for Spring's user destination handling (/user/queue/...)
                    accessor.setUser(auth);

                    // Only log for actual commands, not heartbeats
                    if (accessor.getCommand() != null) {
                        log.debug("📨 STOMP {} | User: {} | Destination: {}",
                                accessor.getCommand(), auth.getName(), accessor.getDestination());
                    }
                } else {
                    log.warn("⚠️ STOMP message with no authentication | Command: {} | Destination: {}",
                            accessor.getCommand(), accessor.getDestination());
                }
            } else {
                log.warn("⚠️ STOMP message with null session attributes | Command: {}", accessor.getCommand());
            }
        } else {
            log.warn("⚠️ STOMP message with null accessor");
        }

        return message;
    }

    @Override
    public void afterSendCompletion(Message<?> message, MessageChannel channel, boolean sent, Exception ex) {
        // Clear SecurityContext after message processing (cleanup)
        SecurityContextHolder.clearContext();
    }
}

