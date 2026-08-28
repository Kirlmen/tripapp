package com.tripapp.backend.auth.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import com.tripapp.backend.auth.AbstractAuthService;
import com.tripapp.backend.auth.AuthConstants;
import com.tripapp.backend.auth.TokenService;
import com.tripapp.backend.auth.security.CustomJwtAuthenticationConverter;
import com.tripapp.backend.shared.constants.EnvConstants;
import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenValidator;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Configuration class for the Google/Apple and internal JWT token encoding/decoding via {@code Nimbus/JOSE} library.
 * @see TokenService
 * @see CustomTokenAuthenticationEntryPoint
 * @see CustomJwtValidator
 * @see CustomJwtAuthenticationConverter
 * @author Volkan Bayrak
 */
@Configuration
@RequiredArgsConstructor
public class JwtConfig {
	private final Environment env;
	private final CustomJwtValidator customJwtValidator;

	/**
	 * JwtDecoder instance method to decode {@code id token} of Google.
	 *   <p>Internally, Caching JWK Set via Nimbus.
	 *   <p>Validating via {@linkplain OAuth2TokenValidator} and {@linkplain JwtTimestampValidator}
	 * @param registrationRepository Injected by Spring to retrieve {@linkplain ClientRegistration} object of Google.
	 * @return Decoder by using the library of {@linkplain NimbusJwtDecoder}
	 */
	@Bean(AuthConstants.GOOGLE_JWT_DECODER)
	public JwtDecoder googleJwtDecoder(ClientRegistrationRepository registrationRepository) {
		ClientRegistration google = registrationRepository.findByRegistrationId(EnvConstants.GOOGLE);
		// Delegate to shared helper (no provider-specific extra validators for Google currently)
		return buildOidcDecoder(google);
	}

	/**
	 * JwtDecoder instance method to decode {@code id token} of Apple.
	 *   <p>Internally, Caching JWK Set via Nimbus.
	 *   <p>Validating via {@linkplain OAuth2TokenValidator}, {@linkplain JwtTimestampValidator}
	 *   <p>Checkout {@link AbstractAuthService} to see nonce validation in the id token. {@code validateNonce()}
	 * @param registrationRepository Injected by Spring to retrieve {@linkplain ClientRegistration} object of Apple.
	 * @return Decoder by using the library of {@linkplain NimbusJwtDecoder}
	 */
	@Bean(AuthConstants.APPLE_JWT_DECODER)
	public JwtDecoder appleJwtDecoder(ClientRegistrationRepository registrationRepository) {
		ClientRegistration apple = registrationRepository.findByRegistrationId("apple");
		// Apple-specific extra validators (e.g., nonce) can be added here later by passing additional validators.
		return buildOidcDecoder(apple);
	}

	/**
	 * Helper method centralizing construction of provider-specific OIDC JwtDecoders.
	 * <p> - Builds a Nimbus decoder with the provider JWK Set URI (benefits from internal caching)
	 * <p> - Applies standard OIDC ID token + timestamp validators
	 * <p> - Optionally appends additional provider-specific validators
	 * <p>
	 * Keeping this private confines abstraction to configuration and avoids premature public API.
	 *
	 * @param registration the {@link ClientRegistration} for the external provider
	 * @param additionalValidators optional extra validators for the future.
	 * @return configured {@link JwtDecoder}
	 */
	@SafeVarargs
	@SuppressWarnings({"varargs","unchecked"})
	private JwtDecoder buildOidcDecoder(ClientRegistration registration, OAuth2TokenValidator<Jwt>... additionalValidators) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(
						registration.getProviderDetails().getJwkSetUri())
				.build();

		OAuth2TokenValidator<Jwt> oidcValidator = new OidcIdTokenValidator(registration);
		JwtTimestampValidator tokenTimeValidator = new JwtTimestampValidator(Duration.ofMinutes(AuthConstants.IDTOKEN_CLOCKSKEW_MINUTES));

		List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
		validators.add(oidcValidator);
		validators.add(tokenTimeValidator);
		if (additionalValidators != null && additionalValidators.length > 0) {
			validators.addAll(Arrays.asList(additionalValidators));
		}

		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				validators.toArray(new OAuth2TokenValidator[0])
		));
		return decoder;
	}

	/**
	 * Jwt decoder for our internal access token. It uses only one key from the env to decode the token.
	 * <p> It validates the token via {@link CustomJwtValidator} that extends from the {@link OAuth2TokenValidator}
	 * @return {@link NimbusJwtDecoder} instance for Spring to use.
	 */
	@Bean(AuthConstants.DEFAULT_JWT_DECODER)
	@Primary
	public JwtDecoder jwtDecoder(){
		SecretKey key = new SecretKeySpec(Objects.requireNonNull(env.getProperty(EnvConstants.JWT_SECRET)).getBytes(), AuthConstants.HMAC_SHA_256);
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).build();

		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
				new JwtTimestampValidator(),
				customJwtValidator
		));
		return decoder;
	}

	/**
	 * A {@link NimbusJwtEncoder} instance bean for the generation of our access token.
	 * Uses a secret key from the environment variable and HMAC_SHA_256 algorithm for JWT signing.
	 * The secret key serves as the input for the HMAC_SHA_256 signing algorithm.
	 * @return {@link NimbusJwtEncoder} instance with the {@link JWKSource}
	 */
	@Bean(AuthConstants.DEFAULT_ENCODER)
	public JwtEncoder jwtEncoder() {
		String jwtSecret = env.getProperty(EnvConstants.JWT_SECRET);
		if (jwtSecret == null || jwtSecret.trim().isEmpty()) {
			throw new GeneralException(ErrorCode.TOKEN_SECRET_NOT_CONFIGURED);
		}
		SecretKeySpec key = new SecretKeySpec(jwtSecret.getBytes(), AuthConstants.HMAC_SHA_256);
		JWK jwk = new OctetSequenceKey.Builder(key)
				.algorithm(JWSAlgorithm.HS256)
				.keyID(AuthConstants.KID_TRIPAPP)
				.build();

		JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(new JWKSet(jwk));
		return new NimbusJwtEncoder(jwkSource);
	}

	@Bean
	Converter<Jwt, AbstractAuthenticationToken> customJwtConverter(){
		return new CustomJwtAuthenticationConverter(jwtAuthenticationConverter());
	}

	/**
	 * Authentication Converter method to add the {@code "ROLE_"} prefix of the {@code "role"} claim's value.
	 * @return {@link JwtAuthenticationConverter} instance.
	 */
	@Bean
	public JwtAuthenticationConverter jwtAuthenticationConverter(){
		var converter = new JwtGrantedAuthoritiesConverter();
		converter.setAuthorityPrefix("ROLE_");
		converter.setAuthoritiesClaimName(AuthConstants.ROLE_CLAIM_KEY);

		var jwtConverter = new JwtAuthenticationConverter();
		jwtConverter.setJwtGrantedAuthoritiesConverter(converter);
		return  jwtConverter;
	}
}
