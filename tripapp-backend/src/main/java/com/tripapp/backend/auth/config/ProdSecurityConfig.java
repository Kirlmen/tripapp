package com.tripapp.backend.auth.config;

import com.tripapp.backend.auth.AuthConstants;
import com.tripapp.backend.auth.TokenService;
import com.tripapp.backend.shared.constants.EnvConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * A Configuration class for the Spring Security.
 * <p>
 * Configured {@link #filterChain(HttpSecurity)} for {@code 'prod'} environment of Spring.
 * <p>
 * Authentication is enabled. An internal Access+Refresh Token flow, Ip Rate Limiting and Custom Http Headers are required.
 * <p>
 * It will get created on {@code "prod"} profile. This class is not suitable for testing on a computer.
 *
 * @author Volkan Bayrak
 */
@Configuration
@Profile("prod")
@EnableWebSecurity
@RequiredArgsConstructor
public class ProdSecurityConfig {

	private final Environment env;
	private final JwtConfig jwtConfig;
	private final TokenService tokenService;
	private final CustomTokenAuthenticationEntryPoint customEntryPoint;

	@Value("${swagger.auth.username}")
	private String swaggerUsername;

	@Value("${swagger.auth.password}")
	private String swaggerPassword;

	/**
	 * Swagger UI security filter chain - Basic auth protection for API documentation
	 */
	@Bean
	@Order(1)
	public SecurityFilterChain swaggerSecurityFilterChain(HttpSecurity http) throws Exception {
		http
			.securityMatcher("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
				.hasRole("SWAGGER_USER")
				.anyRequest().authenticated()
			)
			.httpBasic(httpBasic -> httpBasic.realmName("TripApp API Documentation"))
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

		return http.build();
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		http
				.sessionManagement(sessionConfig -> sessionConfig
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/auth/google/callback", "/api/auth/google", "/api/auth/apple",
								"/api/auth/refresh", "/actuator/**", "/error", "/favicon.ico").permitAll()
						.requestMatchers("/api/auth/onboard").hasRole("ONBOARDING")
						.requestMatchers("/api/auth/mock").hasAnyRole("ONBOARDING", "USER")
						.anyRequest().authenticated())
				.oauth2Client(clientConfig -> clientConfig
						.clientRegistrationRepository(registrationRepository()))
				.oauth2ResourceServer(configure -> configure
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConfig.customJwtConverter()))
						.authenticationEntryPoint(customEntryPoint))
				.addFilterAfter(new AuditLoggingFilter(), AuthorizationFilter.class)
				.csrf(AbstractHttpConfigurer::disable)
				.cors(cors -> cors.configurationSource(corsConfigurationSource()))
				.formLogin(AbstractHttpConfigurer::disable);

		return http.build();
	}

	/**
	 * CORS configuration for production environment.
	 * <p>
	 * Security considerations:
	 * - Native iOS app does NOT need CORS (not browser-based, bypasses CORS entirely)
	 * - Only Swagger UI needs CORS (runs in browser on same domain)
	 * - Restricts to production domain only for security
	 * - Allows credentials for authenticated Swagger UI testing
	 * <p>
	 * This configuration prevents malicious websites from making cross-origin requests
	 * to your API while allowing legitimate Swagger UI testing.
	 *
	 * @return configured CorsConfigurationSource with restricted origins
	 */
	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		// Get backend URL from environment variable, fallback to localhost for dev
		String backendUrl = env.getProperty("BACKEND_URL", "http://localhost:8080");
		configuration.setAllowedOrigins(List.of(backendUrl));
		configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
		configuration.setAllowedHeaders(Arrays.asList(
				"Authorization",
				"Content-Type",
				"Accept",
				"Accept-Language",
				"X-Tripapp-Version",
				"X-Tripapp-Nonce"
		));

		configuration.setExposedHeaders(Arrays.asList(
				"Authorization",
				"X-Rate-Limit-Remaining",
				"X-Rate-Limit-Reset",
				"Cache-Control",
				"Content-Type"
		));

		configuration.setAllowCredentials(true);
		// Cache preflight requests for 1 hour
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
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
			parameters.set("client_secret", clientSecret);
		});
		return client;
	}

	/**
	 * In-memory registration repository for Google/Apple.
	 */
	@Bean
	ClientRegistrationRepository registrationRepository() {
		return new InMemoryClientRegistrationRepository(this.googleClientRegistration(), this.appleClientRegistration());
	}

	/**
	 * Google OAuth2 client registration for production environment.
	 * <p>
	 * Configured with PKCE (Proof Key for Code Exchange)
	 * and redirect uri for IOS Client on Google's Client page. It only works on a native app.
	 * <p>
	 * {@linkplain ClientAuthenticationMethod} configured to {@code NONE} in this Registration to achieve to work with a mobile device.
	 *
	 * @return configured Google {@linkplain ClientRegistration}
	 */
	@Bean
	ClientRegistration googleClientRegistration() {
		return ClientRegistration.withRegistrationId("google")
				.clientId(env.getProperty(EnvConstants.GOOGLE_CLIENTID_PROD))
				.clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.redirectUri(env.getProperty(EnvConstants.GOOGLE_REDIRECT_URI))
				.issuerUri("https://accounts.google.com")
				.scope("openid", "profile", "email")
				.authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
				.tokenUri("https://oauth2.googleapis.com/token")
				.userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
				.jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
				.userNameAttributeName("name")
				.clientName("Google")
				.clientSettings(ClientRegistration.ClientSettings.builder()
						.requireProofKey(true)
						.build())
				.build();
	}

	/**
	 * Apple OAuth2 client registration for production environment.
	 * <p>
	 * Apple Sign In requires specific configuration including form_post response mode
	 * and uses a webhook redirect URI due to Apple only accepts "https" methods. The {@code redirectUri} is a dead url for
	 * this environment. Mobile device never ends up on that uri.
	 * <p>
	 * {@code Client Secret} is generated and injected in {@link #appleTokenResponseClient()}
	 * </p>
	 *
	 * @return configured Apple {@linkplain ClientRegistration}
	 */
	@Bean
	ClientRegistration appleClientRegistration() {
		// Get backend URL from environment variable for Apple redirect URI
		String backendUrl = env.getProperty("BACKEND_URL", "http://localhost:8080");
		String appleRedirectUri = backendUrl + "/api/auth/callback";

		return ClientRegistration.withRegistrationId(EnvConstants.APPLE)
				.clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
				.authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
				.clientName(AuthConstants.CLIENT_NAME_APPLE)
				.clientId(env.getProperty(EnvConstants.APPLE_APPID))
				.scope("openid", "name", "email")
				.redirectUri(appleRedirectUri)
				.issuerUri("https://appleid.apple.com")
				.tokenUri("https://appleid.apple.com/auth/oauth2/v2/token")
				.jwkSetUri("https://appleid.apple.com/auth/oauth2/v2/keys")
				.authorizationUri("https://appleid.apple.com/auth/oauth2/v2/authorize?response_mode=form_post") //todo: remove form post to test
				.build();
	}

	/**
	 * Password encoder bean for encoding user passwords.
	 *
	 * @return configured PasswordEncoder
	 */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/**
	 * In-memory user details manager for storing user credentials.
	 *
	 * @return configured UserDetailsService
	 */
	@Bean
	public UserDetailsService userDetailsService() {
		InMemoryUserDetailsManager manager = new InMemoryUserDetailsManager();
		manager.createUser(User.withUsername(swaggerUsername)
				.password(passwordEncoder().encode(swaggerPassword))
				.roles("SWAGGER_USER")
				.build());
		return manager;
	}
}
