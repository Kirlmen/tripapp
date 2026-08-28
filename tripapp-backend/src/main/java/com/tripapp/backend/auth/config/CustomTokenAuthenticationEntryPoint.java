package com.tripapp.backend.auth.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tripapp.backend.shared.dto.ErrorResponseDto;
import com.tripapp.backend.shared.exception.ErrorCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class CustomTokenAuthenticationEntryPoint implements AuthenticationEntryPoint {
	private final BearerTokenAuthenticationEntryPoint delegate = new BearerTokenAuthenticationEntryPoint();
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final MessageSource messageSource;

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
			throws IOException, ServletException {

		//fix for timestamp to JSON error.
		objectMapper.registerModule(new JavaTimeModule());
		objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

		// continue to use WWW-Authenticate header
		delegate.commence(request, response, authException);

		ErrorCode errorCode = resolveErrorCode(authException).orElse(ErrorCode.ACCESS_TOKEN_INVALID);

		response.setStatus(errorCode.getStatus().value());
		response.setContentType("application/json;charset=UTF-8");

		Locale locale = LocaleContextHolder.getLocale();

		Object[] args = authException.getMessage() != null ? new Object[]{authException.getMessage()} : null;

		String localizedMessage = messageSource.getMessage(
				errorCode.getMessageKey(),
				args,
				locale
		);

		var body = new ErrorResponseDto(
				request.getRequestURI(),
				errorCode.getStatus().value(),
				errorCode.getCode(),
				localizedMessage,
				LocalDateTime.now()
		);

		response.getWriter().write(objectMapper.writeValueAsString(body));
	}

	private Optional<ErrorCode> resolveErrorCode(Throwable ex) {
		switch (ex) {
			case null -> {
				return Optional.empty();
			}
			case InsufficientAuthenticationException iae -> {
				return toErrorCode(ErrorCode.ACCESS_TOKEN_REQUIRED);
			}
			case OAuth2AuthenticationException oae -> {
				return toErrorCode(ErrorCode.AUTHENTICATION_EXCEPTION);
			}
			case JwtValidationException jve -> {
				var mapped = toErrorCode(ErrorCode.ACCESS_TOKEN_INVALID);
				if (mapped.isPresent()) return mapped;
			}
			case AuthenticationException ae -> {
				return toErrorCode(ErrorCode.AUTHENTICATION_EXCEPTION);
			}
			default -> throw new IllegalStateException("Unexpected value: " + ex);
		}

		return resolveErrorCode(ex.getCause());
	}

	private Optional<ErrorCode> toErrorCode(ErrorCode code) {
		if (code == null) return Optional.empty();
		return Optional.of(code);
	}
}
