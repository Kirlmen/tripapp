package com.tripapp.backend.auth.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import io.github.bucket4j.caffeine.CaffeineProxyManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.Duration;

/**
 * Bucket4j and Bucket4j's Cache configuration class. There is a general config and a refresh config for the /refresh endpoint.
 * <p> Configuring the bucket size and interval occurs in this class.
 * @author Volkan Bayrak
 */
@Slf4j
@Configuration
@Profile("prod")
public class RateLimitConfig {

	public static final int MAXIMUM_SIZE = 1000;

	/**
	 * Bucket configuration for the common public endpoints. Allows consuming 10 tokens per minute.
	 * @return {@link BucketConfiguration} instance bean.
	 */
	@Bean
	public BucketConfiguration bucketConfiguration(){
		return BucketConfiguration.builder()
				.addLimit(Bandwidth.classic(10, Refill.intervally(10, Duration.ofMinutes(1))))
				.build();
	}

	/**
	 * Bucket configuration of the /refresh endpoint with burst pattern.
	 * <p> Allows immediate burst of 5 tokens, then sustained rate of 15 tokens per 15 minutes.
	 * <p> {@code Access Token} lives for 15 minutes default. For public IPs, burst allows handling
	 * multiple users initially, then throttles to prevent abuse.
	 * @return {@link BucketConfiguration} instance bean.
	 */
	@Bean
	public BucketConfiguration refreshBucketConfiguration(){
		return BucketConfiguration.builder()
				// 5 tokens available immediately
				.addLimit(Bandwidth.classic(5, Refill.intervally(5, Duration.ofMinutes(5))))
				// then 15 tokens over 15 minutes
				.addLimit(Bandwidth.classic(15, Refill.intervally(15, Duration.ofMinutes(15))))
				.build();
	}

	/**
	 * This method is using Bucket4j's Caffeine cache class {@link CaffeineProxyManager}. Defined a 1000 size to cache per ip.
	 * @return a new instance of {@link CaffeineProxyManager}
	 */
	@Bean
	public CaffeineProxyManager<String> rateLimitProxyManager(){
		Caffeine<Object, Object> caffeineBuilder = Caffeine.newBuilder()
				.maximumSize(MAXIMUM_SIZE); //diff ip
		log.info("caffeine rate limiting cache created. size: {}", MAXIMUM_SIZE);

		return new CaffeineProxyManager<>(
				caffeineBuilder,
				Duration.ofMinutes(10)
		);
	}
}
