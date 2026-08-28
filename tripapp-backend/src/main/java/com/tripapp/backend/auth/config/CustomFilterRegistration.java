package com.tripapp.backend.auth.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;

/**
 * Registers the custom {@link FilterRegistrationBean} instances used by authentication endpoints.
 * <p>
 * Configured filters:
 * {@linkplain  IpBasedRateLimitFilter}
 * - {@linkplain  CustomHeaderFilter}
 * <p>
 * Beans are active when the {@code prod} Spring profile is enabled.
 *
 * @see CaffeineCacheConfig
 * @see CustomHeaderFilter
 * @see IpBasedRateLimitFilter
 * @see RateLimitConfig
 * @author Volkan Bayrak
 */
@Configuration
@Profile("prod")
public class CustomFilterRegistration {

	/**
	 * Registers and configures the {@link IpBasedRateLimitFilter} for selected authentication endpoints.
	 * <p>
	 * The filter is assigned the highest precedence so IP rate limiting executes before other filters.
	 * It is restricted to endpoints that are more susceptible to automated abuse:
	 * <ul>
	 *   <li>/api/auth/refresh</li>
	 *   <li>/api/auth/apple</li>
	 *   <li>/api/auth/google</li>
	 * </ul>
	 *
	 * @param ipBasedRateLimitFilter the injected filter implementing per-IP request limiting
	 * @return a configured {@code FilterRegistrationBean} that Spring Boot will register
	 */
	@Bean
	public FilterRegistrationBean<IpBasedRateLimitFilter> ipBasedRateLimitFilterRegistrationBean(IpBasedRateLimitFilter ipBasedRateLimitFilter){
		FilterRegistrationBean<IpBasedRateLimitFilter> registration = new FilterRegistrationBean<>();
		registration.setFilter(ipBasedRateLimitFilter);
		registration.setName("ipBasedRateLimitFilter");
		registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
		registration.addUrlPatterns(
				"/api/auth/refresh",
				"/api/auth/apple",
				"/api/auth/google"
		);
		return registration;
	}

	/**
	 * Registers and configures the {@link CustomHeaderFilter} for selected authentication endpoints.
	 * <p>
	 * The filter is assigned the highest precedence so Custom HTTP Header layer executes before other filters.
	 * It is restricted to endpoints that are more susceptible to automated abuse:
	 * <ul>
	 *   <li>/api/auth/refresh</li>
	 *   <li>/api/auth/apple</li>
	 *   <li>/api/auth/google</li>
	 * </ul>
	 *
	 * @param customHeaderFilter the injected filter implementing per request limiting
	 * @return a configured {@code FilterRegistrationBean} that Spring Boot will register
	 */
	@Bean
	public FilterRegistrationBean<CustomHeaderFilter> customHeaderFilterRegistrationBean(CustomHeaderFilter customHeaderFilter){
		FilterRegistrationBean<CustomHeaderFilter> registrationBean = new FilterRegistrationBean<>();
		registrationBean.setFilter(customHeaderFilter);
		registrationBean.setName("customHeaderFilter");
		registrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE);
		registrationBean.addUrlPatterns(
				"/api/auth/refresh",
				"/api/auth/apple",
				"/api/auth/google"
		);
		return registrationBean;
	}

}
