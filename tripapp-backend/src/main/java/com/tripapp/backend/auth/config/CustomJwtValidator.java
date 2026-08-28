package com.tripapp.backend.auth.config;

import com.tripapp.backend.auth.AuthConstants;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.users.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

@Component
@Slf4j
public class CustomJwtValidator implements OAuth2TokenValidator<Jwt> {
	UserService userService;

	public CustomJwtValidator(UserService userService){
		this.userService = userService;
	}

	/**
	 * Verify the validity and/or constraints of the provided OAuth 2.0 Token.
	 *
	 * @param jwt an OAuth 2.0 token
	 * @return OAuth2TokenValidationResult the success or failure detail of the validation
	 */
	@Override
	public OAuth2TokenValidatorResult validate(Jwt jwt) {

		if(jwt.getExpiresAt() != null && Instant.now().minus(Duration.ofMinutes(1))
				.isAfter(jwt.getExpiresAt())){
			return OAuth2TokenValidatorResult.failure(new OAuth2Error(
					ErrorCode.ACCESS_TOKEN_EXPIRED.getCode(),
					"Token is expired",
					""
					)
			);
		}

		String role = jwt.getClaimAsString(AuthConstants.ROLE_CLAIM_KEY);
		String providerId =  jwt.getSubject();
		String aud = jwt.getAudience().getFirst();

		if(role == null || providerId == null || aud == null){
			return OAuth2TokenValidatorResult.failure(new OAuth2Error(
							ErrorCode.ACCESS_TOKEN_PAYLOAD_INVALID.getCode(),
							"Token payload doesn't contain one of the fields: role, sub, aud",
							""));
		}
		log.info("token info to validate= role: {}, providerId: {}", role, providerId);
		boolean isValid = userService.validateProviderIdAndRoleName(providerId, role);

		if(!isValid || !Objects.equals(aud,AuthConstants.TRIPAPP_BACKEND)) {
			return OAuth2TokenValidatorResult.failure(new OAuth2Error(
					ErrorCode.ACCESS_TOKEN_INVALID.getCode(),
					"Access Token is invalid",
					""));
		}

		return OAuth2TokenValidatorResult.success();
	}
}
