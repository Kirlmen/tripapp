package com.tripapp.backend.auth.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.concurrent.TimeUnit;

/**
 * Cache configuration class of a Caffeine cache library. Configuring the cache of header nonce.
 * <p>
 * This class contains {@link #cacheManager()} and {@link #nonceCacheBuilder()}
 * <p>
 * Cache config:
 * {@code .maximumSize(1000)}
 * {@code .expireAfterAccess(10, TimeUnit.MINUTES)}
 * {@code .recordStats()}
 * <p>
 * Caching the headers starts on:
 *
 * @author Volkan Bayrak
 * @see CustomHeaderFilter
 * @see CustomFilterRegistration
 */
@Slf4j
@Configuration
@Profile("prod")
public class CaffeineCacheConfig {
	public static final String NONCE_CACHE = "nonceCache";
	public static final int MAXIMUM_SIZE = 1000;
	public static final int DURATION = 10;

	/**
	 * Configures and provides a {@link CacheManager} bean for the nonce cache.
	 * <p>
	 * This method creates a {@link CaffeineCacheManager} instance and associates it with the
	 * {@code nonceCache} cache.
	 * <p>
	 * The cache manager is configured using the builder method
	 * {@link #nonceCacheBuilder()}, which defines the cache's behavior.
	 * @return A configured CacheManager instance for the {@code nonceCache}.
	 */
	@Bean("nonceCacheManager")
	public CacheManager cacheManager() {
		CaffeineCacheManager cacheManager = new CaffeineCacheManager(NONCE_CACHE);
		cacheManager.setCaffeine(nonceCacheBuilder());
		log.info("nonceCache created. size: {}, expire: {} ", MAXIMUM_SIZE, DURATION);
		return cacheManager;
	}

	/**
	 * Builder of the <b>nonceCache</b> instance.
	 * <p>
	 * This method creates a cache with the following configurations:
	 * - Maximum size of 1000 entries.
	 * - Entries expire 10 minutes after their last access.
	 * - Statistics recording.
	 *
	 * @return A configured Caffeine cache builder instance.
	 */
	private Caffeine<Object, Object> nonceCacheBuilder() {
		return Caffeine.newBuilder()
				.maximumSize(MAXIMUM_SIZE)
				.expireAfterAccess(DURATION, TimeUnit.MINUTES)
				.recordStats();

	}
}
