package com.tripapp.backend.shared.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI/Swagger configuration for TripApp Backend API
 * Provides comprehensive API documentation with security schemes
 * and environment-specific server configurations.
 * @author Volkan Bayrak
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "TripApp Backend API",
        version = "1.0.0",
        description = """
            TripApp Backend REST API providing OAuth2 authentication (Google, Apple),
            user management, and trip planning functionality.
            
            ## Authentication
            Most endpoints require Bearer token authentication. Use the `/api/auth/google`
            or `/api/auth/apple` endpoints to authenticate and obtain tokens.
            
            ## Required Security Headers (Cloud Only)
            The following authentication endpoints require additional security headers in production:
            - `/api/auth/google`
            - `/api/auth/apple`
            - `/api/auth/refresh`
            
            **Required Headers:**
            - `X-Tripapp-Version`: Semantic version (e.g., "1.2.3")
            - `X-Tripapp-Nonce`: Anti-replay nonce in format "timestamp:uuid" (ISO 8601 timestamp + UUID)
            - `Accept-Language`: Language preference for error messages (e.g., "en", "de", "pl", "tr")
            
            ## Rate Limiting (Cloud Only)
            Authentication endpoints are protected by IP-based rate limiting using Bucket4j with Caffeine cache:
            
            **Default Endpoints** (`/api/auth/google`, `/api/auth/apple`):
            - **Limit**: 10 requests per minute per IP
            - **Refill**: 10 tokens every 1 minute
            - **Headers**: `X-Rate-Limit-Remaining`, `X-Rate-Limit-Reset`
            - **429 Response**: `{"error":"Rate limit exceeded"}`
            
            **Refresh Endpoint** (`/api/auth/refresh`) - Dual Bandwidth Design:
            - **Burst Capacity**: 5 tokens (refills every 5 minutes)
            - **Sustained Capacity**: 15 tokens (refills every 15 minutes)
            - **Logic**: Allows immediate burst of 5 requests, then throttles to prevent abuse
            - **Headers**: `X-Rate-Limit-Remaining` -> Remaining tokens in the bucket, `X-Rate-Limit-Reset` -> Seconds on reset.
            
            **Technical Details**:
            - Rate limits are tracked per IP address with separate buckets for auth vs refresh endpoints
            - Supports `X-Forwarded-For` header for proxied requests
            - Uses Caffeine cache with 1000 IP capacity and 10-minute expiration
            - Bucket keys: `{ip}:auth` for default endpoints, `{ip}:refresh` for refresh endpoint
            """,
        contact = @Contact(
            name = "Volkan Bayrak",
            email = "vbayrak@edu.cdv.pl"
        ),
        license = @License(
            name = "Private License",
            url = "${BACKEND_URL:https://tripapp-backend-cloud.onrender.com}/license"
        )
    ),
    servers = {
        @Server(
            url = "http://localhost:8080",
            description = "Development Server"
        ),
        @Server(
            url = "${BACKEND_URL:https://tripapp-backend-cloud.onrender.com}",
            description = "Production Server (Hetzner)"
        )
    }
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "JWT Bearer token authentication. Obtain tokens via /api/auth/google or /api/auth/apple endpoints."
)
public class OpenApiConfig {

    /**
     * Global OpenAPI configuration with reusable header parameters
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .components(new Components()
                .addParameters("X-Tripapp-Version", new Parameter()
                    .name("X-Tripapp-Version")
                    .in("header")
                    .required(true)
                    .description("Application version in semantic versioning format (e.g., 1.2.3). Required for production authentication endpoints.")
                    .example("1.2.3")
                    .schema(new Schema<String>()
                        .type("string")
                        .pattern("\\d+\\.\\d+\\.\\d+")
                    )
                )
                .addParameters("X-Tripapp-Nonce", new Parameter()
                    .name("X-Tripapp-Nonce")
                    .in("header")
                    .required(true)
                    .description("Anti-replay nonce in format 'timestamp:uuid'. Timestamp must be ISO 8601 format within 1-minute clock skew. Each nonce can only be used once.")
                    .example("2025-10-02T14:30:45.123Z:550e8400-e29b-41d4-a716-446655440000")
                    .schema(new Schema<String>()
                        .type("string")
                        .pattern("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{3})?Z:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
                    )
                )
                .addParameters("Accept-Language", new Parameter()
                    .name("Accept-Language")
                    .in("header")
                    .required(false)
                    .description("Language preference for error messages and localized content. Supported languages: en (English), de (German), pl (Polish), tr (Turkish)")
                    .example("en")
                    .schema(new Schema<String>()
                        .type("string")
                        .pattern("^(en|de|pl|tr)$")
                    )
                )
            );
    }
}
