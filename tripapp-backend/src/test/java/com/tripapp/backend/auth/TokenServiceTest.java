package com.tripapp.backend.auth;

import com.tripapp.backend.shared.constants.EnvConstants;
import com.tripapp.backend.users.Authority;
import com.tripapp.backend.users.RoleConstants;
import com.tripapp.backend.users.UsersDto;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import javax.crypto.spec.SecretKeySpec;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = {
		TokenServiceTest.TestConfig.class,
		TokenService.class
})
@org.springframework.test.context.TestPropertySource(properties = {
		"JWT_SECRET=test-secret-key-for-jwt-token-generation-minimum-256-bits-long",
		"provider.apple.id=test-apple-client-id"
})
class TokenServiceTest {

	@Configuration
	static class TestConfig {

		@Bean
		public JwtEncoder jwtEncoder(Environment env) {
			String jwtSecret = env.getProperty(EnvConstants.JWT_SECRET);
			SecretKeySpec key = new SecretKeySpec(jwtSecret.getBytes(), AuthConstants.HMAC_SHA_256);
			JWK jwk = new OctetSequenceKey.Builder(key)
					.algorithm(JWSAlgorithm.HS256)
					.keyID(AuthConstants.KID_TRIPAPP)
					.build();
			JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(new JWKSet(jwk));
			return new NimbusJwtEncoder(jwkSource);
		}

		@Bean
		public JwtDecoder jwtDecoder(Environment env) {
			String jwtSecret = env.getProperty(EnvConstants.JWT_SECRET);
			SecretKeySpec key = new SecretKeySpec(jwtSecret.getBytes(), AuthConstants.HMAC_SHA_256);
			return NimbusJwtDecoder.withSecretKey(key).build();
		}
	}

	@Autowired
	private TokenService tokenService;

	@Autowired
	private JwtDecoder jwtDecoder;

	@MockitoBean
	private RefreshTokenRepository refreshTokenRepository;

	@Test
	void testGenerateAccessToken_ValidUsersDto_ShouldReturnToken() {
		// Arrange
		UsersDto validUser = new UsersDto("test@example.com", "Test User", "google", "providerId123");
		validUser.setAuthority(new Authority(RoleConstants.USER_ID, RoleConstants.USER));

		// Act
		String token = tokenService.generateAccessToken(validUser);

		// Print the generated token to console
		System.out.println("===========================================");
		System.out.println("Generated JWT Token:");
		System.out.println(token);
		System.out.println("===========================================");

		// Assert
		assertNotNull(token, "Token should not be null");
		assertFalse(token.isEmpty(), "Token should not be empty");

		// Decode and verify the claims
		Jwt decodedJwt = jwtDecoder.decode(token);

		assertEquals("providerId123", decodedJwt.getSubject(), "Subject should match provider ID");
		assertEquals(RoleConstants.USER, decodedJwt.getClaim(AuthConstants.ROLE_CLAIM_KEY), "Role claim should match");
		assertEquals("Test User", decodedJwt.getClaim(AuthConstants.NAME_CLAIM_KEY), "Name claim should match");
		assertEquals(AuthConstants.TRIPAPP_BACKEND, decodedJwt.getClaim("iss"), "Issuer should match");
		assertNotNull(decodedJwt.getExpiresAt(), "Token should have expiration time");
		assertNotNull(decodedJwt.getIssuedAt(), "Token should have issued at time");
	}

	// ------------------------------------------------------------------ //
	//  TEST 2 – Token generated for ONBOARDING role must carry that role
	// ------------------------------------------------------------------ //
	@Test
	void testGenerateAccessToken_OnboardingRole_ShouldContainOnboardingRoleClaim() {
		// Arrange
		UsersDto onboardingUser = new UsersDto("onboard@example.com", "New User", "apple", "appleId456");
		onboardingUser.setAuthority(new Authority(RoleConstants.ONBOARDING_ID, RoleConstants.ONBOARDING));

		// Act
		String token = tokenService.generateAccessToken(onboardingUser);
		Jwt decodedJwt = jwtDecoder.decode(token);

		// Assert
		assertEquals(RoleConstants.ONBOARDING, decodedJwt.getClaim(AuthConstants.ROLE_CLAIM_KEY),
				"Token for a new user must carry the ONBOARDING role");
	}

	// ------------------------------------------------------------------ //
	//  TEST 3 – Tokens for two different users must have different subjects
	// ------------------------------------------------------------------ //
	@Test
	void testGenerateAccessToken_TwoDifferentUsers_ShouldHaveDifferentSubjects() {
		// Arrange
		UsersDto userA = new UsersDto("a@example.com", "User A", "google", "providerIdAAA");
		userA.setAuthority(new Authority(RoleConstants.USER_ID, RoleConstants.USER));

		UsersDto userB = new UsersDto("b@example.com", "User B", "google", "providerIdBBB");
		userB.setAuthority(new Authority(RoleConstants.USER_ID, RoleConstants.USER));

		// Act
		String tokenA = tokenService.generateAccessToken(userA);
		String tokenB = tokenService.generateAccessToken(userB);

		Jwt decodedA = jwtDecoder.decode(tokenA);
		Jwt decodedB = jwtDecoder.decode(tokenB);

		// Assert
		assertNotEquals(decodedA.getSubject(), decodedB.getSubject(),
				"Tokens for different users must not share the same subject claim");
	}
}