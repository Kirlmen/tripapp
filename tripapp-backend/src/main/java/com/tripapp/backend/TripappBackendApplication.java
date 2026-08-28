package com.tripapp.backend;

import com.tripapp.backend.shared.integration.r2bucket.R2Properties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@SpringBootApplication
@EnableMethodSecurity
@EnableJpaAuditing(dateTimeProviderRef = "offsetDateTimeProvider")
@EnableConfigurationProperties({R2Properties.class, R2Properties.Folders.class})
public class TripappBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(TripappBackendApplication.class, args);
	}

}
