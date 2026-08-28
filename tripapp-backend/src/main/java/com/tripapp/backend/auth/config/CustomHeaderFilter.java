package com.tripapp.backend.auth.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripapp.backend.auth.exceptions.CustomHeaderException;
import com.tripapp.backend.shared.dto.ErrorResponseDto;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.InvalidAppVersionException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Profile;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.GenericFilterBean;

import java.io.IOException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;

/**
 * Production filter that enforces two security headers:
 * <p>
 * 1. {@code X-Tripapp-Version}: must match semantic version (e.g. 1.2.3).</p>
 * 2. {@code X-Tripapp-Nonce}: value format {@code "timestamp:uuid"}; timestamp freshness and UUID uniqueness
 *    are checked (anti replay) using a cache.
 *<p>
 * On validation failure a 401 JSON error is returned; otherwise the chain continues.
 * @see CustomFilterRegistration
 * @see CaffeineCacheConfig
 * @author Volkan Bayrak
 */
@Component
@Slf4j
@Profile("prod")
public class CustomHeaderFilter extends GenericFilterBean {

	@Qualifier("nonceCacheManager")
	private final CacheManager cacheManager;
	private final MessageSource messageSource;
	private final ObjectMapper objectMapper;

	public CustomHeaderFilter(CacheManager cacheManager,MessageSource messageSource, ObjectMapper objectMapper) {
		this.cacheManager = cacheManager;
		this.messageSource = messageSource;
		this.objectMapper = objectMapper;
	}

	/**
	 * Main filter entry point that validates required security headers.
	 * Validates version and nonce headers before allowing the request to proceed.
	 *
	 * @param request the incoming servlet request
	 * @param response the servlet response
	 * @param chain the filter chain to continue processing
	 * @throws IOException if an I/O error occurs
	 * @throws ServletException if a servlet error occurs
	 */
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest httpRequest = (HttpServletRequest) request;
		HttpServletResponse httpResponse = (HttpServletResponse) response;

		try {
			validateVersionHeader(httpRequest);
			processNonceHeader(httpRequest);
			chain.doFilter(request, response);
		} catch (CustomHeaderException ex) {
			writeErrorResponse(httpRequest, httpResponse, ex.getArgs());
		}
	}

	private void writeErrorResponse(HttpServletRequest request, HttpServletResponse response, Object...args) throws IOException {
		ErrorCode code = ErrorCode.CUSTOM_HEADER_ERROR;
		response.setStatus(code.getStatus().value());
		response.setContentType("application/json");
		Locale locale = LocaleContextHolder.getLocale();
		String localizedMessage = messageSource.getMessage(
			code.getMessageKey(),
				args,
				locale
		);
		ErrorResponseDto body = new ErrorResponseDto(
				request.getRequestURI(),
				code.getStatus().value(),
				code.getCode(),
				localizedMessage,
				java.time.LocalDateTime.now()
		);

		String json = objectMapper.writeValueAsString(body);
		response.getWriter().write(json);

//		String errorJson = String.format(
//				"{\"status\":%d,\"errorCode\":\"%s\",\"message\":\"%s\",\"timestamp\":\"%s\"}",
//				code.getStatus().value(),
//				code,
//				localizedMessage,
//				java.time.LocalDateTime.now()
//		);
//
//		response.getWriter().write(errorJson);
	}


	private void validateVersionHeader(HttpServletRequest request) {
		String version = request.getHeader("X-Tripapp-Version");
		if(StringUtils.isBlank(version)){
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "Version header is blank.");
		}
		if (!version.matches("\\d+\\.\\d+\\.\\d+")) {
			throw new InvalidAppVersionException(ErrorCode.INVALID_APP_VERSION);
		}
	}

	/**
	 * Validates and processes the {@code X-Tripapp-Nonce} header to prevent replay attacks.
	 * <p>
	 * Nonce format must be "timestamp:uuid" where the timestamp is within 1-minute
	 * clock skew tolerance and UUID is valid. Each nonce can only be used once.
	 *
	 * @param request the HTTP request containing the nonce header
	 * @throws CustomHeaderException if nonce validation fails
	 */
	private void processNonceHeader(HttpServletRequest request) {

		String nonceHeader = request.getHeader("X-Tripapp-Nonce");
		log.info("X-Tripapp-Nonce header: '{}'", nonceHeader);
		log.info("X-Tripapp-Version header: '{}'", request.getHeader("X-Tripapp-Version"));

		if (StringUtils.isBlank(nonceHeader)) {
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "Nonce header is blank.");
		}

		int sep = nonceHeader.lastIndexOf(":");
		if (sep <= 0 || sep == nonceHeader.length() - 1) {
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "Invalid nonce format. Expected: timestamp:uuid");
		}

		String timestamp = nonceHeader.substring(0, sep);
		String uuidString = nonceHeader.substring(sep + 1);

		validateUuidFormat(uuidString);

		if (!timestampValidator(timestamp, 1)) {
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "Timestamp header expired");
		}
		storeNonceInCache(nonceHeader);
	}

	private void validateUuidFormat(String uuidString) {
		try {
			UUID.fromString(uuidString);
		} catch (IllegalArgumentException ex) {
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "UUID format is wrong.");
		}
	}


	/**
	 * Validates timestamp is within acceptable clock skew tolerance.
	 * <p>
	 * Checks that timestamp is not older than clockSkew minutes in the past
	 * and not more than clockSkew minutes in the future to prevent replay attacks.
	 *
	 * @param timestamp the ISO 8601 timestamp string to validate
	 * @param clockSkew maximum allowed time difference in minutes
	 * @return true if timestamp is valid
	 * @throws CustomHeaderException if timestamp is expired or invalid
	 */
	private boolean timestampValidator(String timestamp, int clockSkew){
		OffsetDateTime paramTime = OffsetDateTime.parse(timestamp);
		if(OffsetDateTime.now().minus(Duration.ofMinutes(clockSkew)).isAfter(paramTime)){
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR,"Header timestamp is expired.");
		}

		if(OffsetDateTime.now().plus(Duration.ofMinutes(clockSkew)).isBefore(paramTime)){
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "Header timestamp is ambiguous.");
		}
		return true;
	}

	/**
	 * Stores the nonce in cache and checks for replay attacks.
	 * <p>
	 * If nonce already exists in cache, throws exception to prevent replay attack.
	 * Otherwise stores the nonce to prevent future reuse.
	 *
	 * @param nonce the complete nonce string to cache
	 * @throws CustomHeaderException if nonce was already used or cache error occurs
	 */
	private void storeNonceInCache(String nonce) {
		Cache cache = cacheManager.getCache("nonceCache");
		if (cache == null) {
			log.error("NonceCache not found in CacheManager");
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "Cache configuration error");
		}

		if (cache.get(nonce) != null) {
			throw new CustomHeaderException(ErrorCode.CUSTOM_HEADER_ERROR, "Nonce already used - potential replay attack");
		}

		cache.put(nonce, true);
	}


}
