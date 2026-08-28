package com.tripapp.backend.auth.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripapp.backend.auth.security.AuditLogEntry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;

/**
 * AuditLoggingFilter class will log the user's request to the console. Useful for tracking the requests.
 * <p> Logging as a JSON Body. {@code {username, role, http method, api path, status, timestamp}} format.
 * @author Volkan Bayrak
 */
@Slf4j
public class AuditLoggingFilter extends OncePerRequestFilter {

	/**
	 * Creating the new filter to register, ignores swagger/openapi uri to not pollute logging.
	 * <p> It continues on the filter chain due to creating the {@link Authentication} object to log.
	 * Then finally block will run to log the data to the console.
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request,
	                                HttpServletResponse response,
	                                FilterChain filterChain) throws ServletException, IOException {
		//ignoring swagger urls and actuator endpoints
		String uri = request.getRequestURI();
		if (uri.contains("/swagger-ui") || uri.contains("/v3/") || uri.contains("/favicon") || uri.contains("/actuator")) {
			filterChain.doFilter(request, response);
			return;
		}

		try {
			filterChain.doFilter(request, response);
		} finally {
			Authentication auth = SecurityContextHolder.getContext().getAuthentication();

			String username = (auth != null && auth.isAuthenticated()) ? auth.getName() : "ANONYMOUS";

			String roles = (auth != null && auth.getAuthorities() != null) ? auth.getAuthorities().toString() : "[]";


			AuditLogEntry entry = AuditLogEntry.builder()
					.user(username)
					.roles(roles)
					.method(request.getMethod())
					.path(request.getRequestURI())
					.status(response.getStatus())
					.timestamp(OffsetDateTime.now().toString())
					.build();

			log.info(new ObjectMapper().writeValueAsString(entry));
		}


	}
}
