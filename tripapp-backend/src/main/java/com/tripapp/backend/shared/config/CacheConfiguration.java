package com.tripapp.backend.shared.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.lang.NonNull;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import static com.tripapp.backend.shared.constants.AppConstants.*;

/**
 * Primary cache configuration for application-wide caching (profiles, cities, etc.).
 * <p>
 * This is the default CacheManager used by {@code @Cacheable} annotations throughout the app.
 * Separate from the nonce cache manager which is specific to security headers.
 * <p>
 * Cache configuration:
 * - Maximum 5000 entries per cache
 * - 30-minute expiration after last access
 * - Statistics recording enabled for monitoring via Actuator
 *
 * @author Volkan Bayrak
 */
@Slf4j
@Configuration
@EnableCaching
public class CacheConfiguration {

	public static final int CACHE_MAX_SIZE = 5000;
	public static final int CACHE_EXPIRE_MINUTES = 30;

	/**
	 * Primary cache manager for application-wide caching.
	 * Used by {@code @Cacheable} annotations like profiles cache, cities cache, etc.
	 * <p>
	 * Manually binds metrics with the same tag structure as nonceCache: [cache, cache_manager, name]
	 *
	 * @param meterRegistry Micrometer registry for metrics
	 * @return Configured primary CacheManager with statistics enabled
	 */
	@Bean("cacheManager")
	@Primary
	public CacheManager cacheManager(MeterRegistry meterRegistry) {
		CaffeineCacheManager cacheManager = new CaffeineCacheManager() {
			@Override
			@NonNull
			protected Cache createCaffeineCache(@NonNull String name) {
				com.github.benmanes.caffeine.cache.Cache<Object, Object> nativeCache =
						caffeineCacheBuilder(name).build();

				CaffeineCache cache = new CaffeineCache(name, nativeCache);

				// Manually bind with same tag structure as nonceCache: [cache, cache_manager, name]
				CaffeineCacheMetrics.monitor(
						meterRegistry,
						nativeCache,
						name,
						Arrays.asList(
								Tag.of("cache", name),
								Tag.of("cache_manager", "cacheManager"),
								Tag.of("name", name)
						)
				);

				log.info("Cache '{}' created with custom configuration", name);

				return cache;
			}
		};
		log.info("Primary CacheManager initialized with max size: {}, expire after: {} minutes",
				CACHE_MAX_SIZE, CACHE_EXPIRE_MINUTES);
		return cacheManager;
	}

	/**
	 * Caffeine cache builder configuration.
	 * <p>
	 * Key settings:
	 * - {@code maximumSize}: Prevents unlimited cache growth
	 * - {@code expireAfterAccess}: Evicts stale entries
	 * - {@code recordStats}: Enables hit/miss rate tracking for monitoring
	 *
	 * @return Configured Caffeine builder
	 */
	private Caffeine<Object, Object> caffeineCacheBuilder(String cacheName) {
		return switch (cacheName){
			case STYLES_CACHE_NAME -> Caffeine.newBuilder() //interests+traveling styles.
					.maximumSize(50)
					.expireAfterAccess(24, TimeUnit.HOURS)
					.recordStats();
			case HOME_CITIES_CACHE_NAME -> Caffeine.newBuilder() //trending + popular on home screen.
					.maximumSize(100)
					.expireAfterWrite(1, TimeUnit.HOURS)
					.recordStats();
			case CITY_IMAGES_CACHE_NAME -> Caffeine.newBuilder() //triggers on fetchCityImage
					.maximumSize(1000)
					.expireAfterAccess(10, TimeUnit.HOURS)
					.recordStats();
			case FRIENDSLIST_CACHE_NAME -> Caffeine.newBuilder() //triggers on getFriendsList
					.maximumSize(5000)
					.expireAfterAccess(10, TimeUnit.MINUTES)
					.recordStats();
			case BLOCKED_FRIENDS_CACHE_NAME -> Caffeine.newBuilder() //triggers on blocking a friend feature.
					.maximumSize(5000)
					.expireAfterWrite(10, TimeUnit.MINUTES)
					.recordStats();
			case MATCHED_PEOPLE_CACHE_NAME -> Caffeine.newBuilder() //matched pool for the user from the home screen
					.maximumSize(10_000)
					.expireAfterAccess(15, TimeUnit.MINUTES)
					.recordStats();
			case TRIPS_CACHE_NAME -> Caffeine.newBuilder() // user's trips.
					.maximumSize(5000)
					.expireAfterAccess(15, TimeUnit.MINUTES)
					.recordStats();
			case PROFILES_CACHE_NAME -> Caffeine.newBuilder() //bulk profile data of the users.
					.maximumSize(1000)
					.expireAfterAccess(15, TimeUnit.MINUTES)
					.recordStats();
			case CONNECTION_STATUS_CACHE_NAME -> Caffeine.newBuilder()
					.expireAfterWrite(60, TimeUnit.SECONDS)
					.maximumSize(100_000)
					.recordStats();
			default -> Caffeine.newBuilder()
					.maximumSize(CACHE_MAX_SIZE)
					.expireAfterAccess(CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES)
					.recordStats();
		};
	}
}

