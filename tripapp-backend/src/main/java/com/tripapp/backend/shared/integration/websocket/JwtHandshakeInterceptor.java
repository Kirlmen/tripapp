package com.tripapp.backend.shared.integration.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtHandshakeInterceptor implements HandshakeInterceptor {
	private final JwtDecoder jwtDecoder;
	@Override
	public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
		// Log critical WebSocket headers for debugging
		String upgradeHeader = request.getHeaders().getFirst("Upgrade");
		String connectionHeader = request.getHeaders().getFirst("Connection");
		log.debug("🔍 WebSocket Headers | Upgrade: {} | Connection: {} | URI: {}",
				upgradeHeader, connectionHeader, request.getURI());

		String token = extractToken(request);
		if (token == null) {
			log.warn("❌ WebSocket handshake REJECTED | Reason: Missing JWT token | URI: {} | Upgrade: {} | Connection: {}",
					request.getURI(), upgradeHeader, connectionHeader);
			return false;
		}

		try {
			Jwt jwt = jwtDecoder.decode(token);

			//extracting roles for further use.
			List<GrantedAuthority> authorities = List.of(
					new SimpleGrantedAuthority("ROLE_" + jwt.getClaim("role"))
			);

			var principal = new UsernamePasswordAuthenticationToken(
					jwt.getSubject(), null, authorities
			);

			attributes.put("principal", principal);
			log.info("✅ WebSocket handshake ACCEPTED | User: {} | URI: {} | Upgrade: {} | Connection: {}",
					jwt.getSubject(), request.getURI(), upgradeHeader, connectionHeader);
			return true;
		} catch (Exception e) {
			log.error("❌ WebSocket handshake REJECTED | Reason: JWT validation failed | URI: {} | Error: {}",
					request.getURI(), e.getMessage(), e);
			return false;
		}
	}

	/**
	 * Extracts JWT token from either Authorization header or query parameter.
	 * Query parameter is needed for browser WebSocket connections since browsers
	 * cannot send custom headers during WebSocket handshake.
	 */
	private String extractToken(ServerHttpRequest request) {
		// First try Authorization header (for native apps like iOS)
		var headers = request.getHeaders();
		String authHeader = headers.getFirst("Authorization");

		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			return authHeader.substring(7);
		}

		// Fallback: check query parameter (for browser testing)
		String query = request.getURI().getQuery();
		if (query != null) {
			for (String param : query.split("&")) {
				if (param.startsWith("token=")) {
					return param.substring(6);
				}
			}
		}

		return null;
	}

	@Override
	public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {
		if (exception != null) {
			log.error("🔥 WebSocket afterHandshake ERROR | URI: {} | Error: {}",
					request.getURI(), exception.getMessage(), exception);
		}
	}
}
