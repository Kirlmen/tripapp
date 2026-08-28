package com.tripapp.backend.auth;

import com.tripapp.backend.auth.config.JwtConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.jwt.JwtEncoder;

/**
 * Test configuration for TokenService tests.
 * Only loads the beans necessary for token generation testing.
 */
@TestConfiguration
@Import(JwtConfig.class)
public class TokenServiceTestConfiguration {

    @Bean
    public TokenService tokenService(@Qualifier(AuthConstants.DEFAULT_ENCODER) JwtEncoder encoder,
                                     Environment env,
                                     RefreshTokenRepository refreshTokenRepository) {
        return new TokenService(encoder, env, refreshTokenRepository);
    }
}

