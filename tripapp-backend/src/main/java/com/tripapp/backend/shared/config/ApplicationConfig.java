package com.tripapp.backend.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Configuration
public class ApplicationConfig {

	@Bean
	public DateTimeProvider offsetDateTimeProvider() {
		return () -> Optional.of(OffsetDateTime.now(ZoneOffset.UTC));
	}
}
