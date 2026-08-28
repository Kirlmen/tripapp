package com.tripapp.backend.auth.config;

import com.tripapp.backend.auth.AuthConstants;
import com.tripapp.backend.auth.TokenService;
import com.tripapp.backend.shared.constants.EnvConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * A Configuration class for the Spring Security.
 * <p>
 * Configured {@link #filterChain(HttpSecurity)} for {@code 'dev'} environment of Spring.
 * <p>
 * Authentication is disabled in this configuration. Providers are configured for WebClients to test it out of the Social Login.
 *
 * <li>Google Login Link</a> for testing. Fill the "?" {@code https://accounts.google.com/o/oauth2/v2/auth?scope=?&response_type=?code&redirect_uri=?&client_id=?&code_challenge_method=S256&code_challenge=?&state=?}</li>
 * <li>Apple Login Link</a> for testing. Fill the "?" {@code https://appleid.apple.com/auth/authorize?client_id=?&redirect_uri=?&response_type=code&state=?&scope=?&response_mode=form_post&nonce=?}</li>
 * These links will allow us to grab the Authorization code to mock the auth flow. Normally, frontend will send us that code.
 * @author Volkan Bayrak
 */
@Configuration
@Profile("dev")
@EnableWebSecurity
@RequiredArgsConstructor
@Slf4j
public class DevSecurityConfig {


	private final Environment env;
	private final TokenService tokenService;
	private final JwtConfig jwtConfig;

	/**
	 * Configures the security filter chain for the development environment.
	 * <p>
	 * Sets up stateless sessions, permits all auth endpoints, configures OAuth2 client,
	 * and adds audit logging. CSRF and CORS are disabled for development convenience.
	 *
	 * @param http the HttpSecurity to configure
	 * @return configured SecurityFilterChain
	 * @throws Exception if configuration fails
	 */
	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		http
				.sessionManagement(sessionConfig -> sessionConfig
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/auth/google/callback","/api/auth/google", "/api/auth/apple", "/api/auth/refresh", "/actuator/**", "/error", "/favicon.ico", "/swagger-ui/**", "/v3/**").permitAll()
						//.requestMatchers("/api/auth/onboard").hasRole("ONBOARDING")
						//.requestMatchers("/api/auth/mock").hasAnyRole("ONBOARDING", "USER")
						.anyRequest().permitAll())
				.oauth2Client(clientConfig -> clientConfig
						.clientRegistrationRepository(registrationRepository()))
				.oauth2ResourceServer(configure -> configure
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConfig.customJwtConverter())))
						//.authenticationEntryPoint(new CustomTokenAuthenticationEntryPoint()))
				.addFilterAfter(new AuditLoggingFilter(), AuthorizationFilter.class)
				.csrf(AbstractHttpConfigurer::disable)
				// Allow all origins in dev so Swagger UI (browser) can call localhost:8080
				.cors(cors -> cors.configurationSource(devCorsConfigurationSource()))
				.formLogin(AbstractHttpConfigurer::disable);

		return http.build();
	}

	/**
	 * Permissive CORS configuration for local development.
	 * Allows Swagger UI (running in browser) to make requests to localhost:8080.
	 * NOT safe for production — only active under the 'dev' profile.
	 */
	@Bean
	CorsConfigurationSource devCorsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOriginPatterns(List.of("*")); // allow all origins locally
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("*"));
		config.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

	/**
	 * Standard Authorization Code -> Token client used for code exchange.
	 */
	@Bean("defaultResponseClient")
	OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> accessTokenResponseClient() {
		return new RestClientAuthorizationCodeTokenResponseClient();
	}

	/**
	 * Apple-specific token response client with dynamic client secret generation.
	 * <p>
	 * Apple requires a JWT-based client secret. Currently, we are generating for each request. Can be changed to up to 6 months.
	 * <p>
	 * This client adds a parameter of {@code clientSecret} that will inject to the generated Apple's JWT Secret.
	 *
	 * @return configured OAuth2AccessTokenResponseClient for Apple
	 */
	@Bean(AuthConstants.APPLE_RESPONSE_CLIENT)
	OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> appleTokenResponseClient() {
		RestClientAuthorizationCodeTokenResponseClient client = new RestClientAuthorizationCodeTokenResponseClient();
		client.setParametersCustomizer(parameters -> {
			String clientSecret = tokenService.generateAppleClientSecret();
			parameters.set("client_secret", clientSecret);});
		return client;
	}

	/**
	 * In-memory registration repository for Google/Apple webclients. (dev profile).
	 */
	@Bean
	ClientRegistrationRepository registrationRepository() {
		return new InMemoryClientRegistrationRepository(this.googleClientRegistration(), this.appleClientRegistration());
	}

	/**
	 * Google OAuth2 client registration for development environment.
	 * <p>
	 * Configured with PKCE (Proof Key for Code Exchange)
	 * and localhost redirect URI for local development.
	 * <p>
	 * Redirect uri has to be changed for testing on mobile to IOS Client of Google.
	 *
	 * @return configured Google {@linkplain ClientRegistration}
	 */
	@Bean
	ClientRegistration googleClientRegistration() {
		return ClientRegistration.withRegistrationId("google")
				.clientId(env.getProperty(EnvConstants.GOOGLE_CLIENTID))
				.clientSecret(env.getProperty(EnvConstants.GOOGLE_SECRET))
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri("http://localhost:8080/api/auth/google/callback")
				.issuerUri("https://accounts.google.com")
				.scope("openid", "profile", "email")
				.authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
				.tokenUri("https://oauth2.googleapis.com/token")
				.userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
				.jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
				.userNameAttributeName("sub")
				.clientName("Google")
				.clientSettings(ClientRegistration.ClientSettings.builder()
						.requireProofKey(true)
						.build())
				.build();
	}

	/**
	 * Apple OAuth2 client registration for development environment.
	 * <p>
	 * Apple Sign In requires specific configuration including form_post response mode
	 * and uses a webhook redirect URI due to Apple only accepts "https" methods.
	 *<p>
	 * {@code Client Secret} is generated and injected in {@link #appleTokenResponseClient()}
	 *</p>
	 * @return configured Apple {@linkplain ClientRegistration}
	 */
	@Bean
	ClientRegistration appleClientRegistration(){
		return ClientRegistration.withRegistrationId("apple")
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.clientName(AuthConstants.CLIENT_NAME_APPLE)
				.clientId(env.getProperty(EnvConstants.APPLE_CLIENTID))
				.scope("openid","name","email")
				.redirectUri("https://hkdk.events/3bar01l0axfbsc")
				.issuerUri("https://appleid.apple.com")
				.tokenUri("https://appleid.apple.com/auth/oauth2/v2/token")
				.jwkSetUri("https://appleid.apple.com/auth/oauth2/v2/keys")
				.authorizationUri("https://appleid.apple.com/auth/oauth2/v2/authorize?response_mode=form_post")
				.build();
	}
}
