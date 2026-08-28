package com.tripapp.backend.auth.config;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.EstimationProbe;
import io.github.bucket4j.caffeine.CaffeineProxyManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.GenericFilterBean;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Ip rate-limiting filter leveraging of Bucket4j Library with Caffeine Cache to caching ip of the request.
 * <p>
 * Configuration of the cache has provided by the Bucket4J library. Look: {@linkplain CaffeineProxyManager}
 * @see RateLimitConfig
 * @see CustomFilterRegistration
 * @author Volkan Bayrak
 */
@Component
@Slf4j
@Profile("prod")
public class IpBasedRateLimitFilter extends GenericFilterBean {

	private final CaffeineProxyManager<String> rateLimitProxyManager;
	private final BucketConfiguration defaultBucketConfiguration;
	private final BucketConfiguration refreshBucketConfiguration;

	public IpBasedRateLimitFilter(
			CaffeineProxyManager<String> rateLimitProxyManager,
			@Qualifier("bucketConfiguration") BucketConfiguration defaultBucketConfiguration,
			@Qualifier("refreshBucketConfiguration") BucketConfiguration refreshBucketConfiguration
	){
		this.rateLimitProxyManager = rateLimitProxyManager;
		this.defaultBucketConfiguration = defaultBucketConfiguration;
		this.refreshBucketConfiguration = refreshBucketConfiguration;
	}

	/**
	 * Applies IP-based rate limiting for public APIs and also different rate-limiting bucket for /refresh endpoint.
	 * <p>
	 * Logic:
	 * <ol>
	 *   <li>Resolve client IP (supports X-Forwarded-For).</li>
	 *   <li>Detect whether the request targets the refresh endpoint.</li>
	 *   <li>Select the appropriate Bucket4j {@link BucketConfiguration} (normal vs refresh).</li>
	 *   <li>Build or retrieve a token bucket keyed by IP + request type.</li>
	 *   <li>Expose remaining tokens and reset time via response headers:
	 *       <ul>
	 *         <li>X-Rate-Limit-Remaining – current available tokens.</li>
	 *         <li>X-Rate-Limit-Reset – seconds until full refill.</li>
	 *       </ul>
	 *   </li>
	 *   <li>If a token is available, the chain continues; otherwise respond 429 with JSON body.</li>
	 * </ol>
	 *
	 * Concurrency: Bucket4j + Caffeine handle atomic token consumption.
	 *
	 * @param request
	 * @param response
	 * @param chain
	 * @throws IOException
	 * @throws ServletException
	 */
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
		HttpServletResponse httpResponse = (HttpServletResponse) response;
		HttpServletRequest httpRequest = (HttpServletRequest) request;

		String clientIp = getClientIp(httpRequest);
		String requestUri = httpRequest.getRequestURI();
		boolean isRefresh = requestUri != null && requestUri.startsWith("/api/auth/refresh");

		BucketConfiguration config = isRefresh ? refreshBucketConfiguration : defaultBucketConfiguration;
		String bucketKey = clientIp + (isRefresh ? ":refresh" : ":auth");

		Bucket bucket = rateLimitProxyManager.builder()
				.build(bucketKey, config);

		long capacity = config.getBandwidths()[0].getCapacity();
		EstimationProbe fullProbe = bucket.estimateAbilityToConsume(capacity);
		long resetSeconds = TimeUnit.SECONDS.convert(fullProbe.getNanosToWaitForRefill(), TimeUnit.NANOSECONDS);

		httpResponse.setHeader("X-Rate-Limit-Remaining", String.valueOf(bucket.getAvailableTokens()));
		httpResponse.setHeader("X-Rate-Limit-Reset", String.valueOf(resetSeconds));

		if(bucket.tryConsume(1)){
			chain.doFilter(request,response);
		}else {
			httpResponse.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
			httpResponse.setContentType("application/json");
			httpResponse.getWriter().write("{\"error\":\"Rate limit exceeded\"}");
		}
	}

	/**
	 * It can directly get the ip address or if the server runs on a proxy,
	 * it will use the header {@code X-Forwarded-For} to return the ip.
	 * @param request {@link HttpServletRequest} to get the user's ip address.
	 * @return ip address of the user.
	 */
	private String getClientIp(HttpServletRequest request){
		String xForwardedFor = request.getHeader("X-Forwarded-For");
		if(xForwardedFor != null && !xForwardedFor.isEmpty()){
			return xForwardedFor.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}
