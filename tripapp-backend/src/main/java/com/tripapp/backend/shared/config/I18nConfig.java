package com.tripapp.backend.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.time.Duration;
import java.util.Locale;

/**
 * Internalization configuration class.
 * @author Volkan Bayrak
 * @see com.tripapp.backend.shared.exception.ErrorCode
 */
@Configuration
public class I18nConfig {

	public static final int CACHE_SECONDS = (int) Duration.ofHours(1).getSeconds();

	/**
	 * Configures and provides an AcceptHeaderLocaleResolver bean for handling locale resolution
	 * based on the "{@code Accept-Language}" request header.
	 * <p>
	 * This resolver will use Locale.ENGLISH as the default locale if no locale is specified.
	 * @return an {@link AcceptHeaderLocaleResolver} instance configured with a default locale of Locale.ENGLISH
	 */
	@Bean
	AcceptHeaderLocaleResolver headerLocaleResolver(){
		AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
		localeResolver.setDefaultLocale(Locale.ENGLISH);
		return localeResolver;
	}


	/**
	 * Configures a {@link ResourceBundleMessageSource} bean for providing localized messages
	 * based on resource bundles.
	 * <p>
	 * The resource bundles will be identified by the base name specified in the configuration,
	 * and the message source will use UTF-8 encoding by default.
	 * <p>
	 * The code will be used as
	 * a default message if no message is found for a given code. Additionally, a caching
	 * mechanism with a defined duration is applied to improve performance.
	 *
	 * @return a configured {@link ResourceBundleMessageSource} instance for internationalization.
	 */
	@Bean
	ResourceBundleMessageSource messageSource(){
		ResourceBundleMessageSource source = new ResourceBundleMessageSource();
		source.setBasenames("i18n/messages");
		source.setDefaultEncoding("UTF-8");
		source.setUseCodeAsDefaultMessage(true);
		source.setCacheSeconds(CACHE_SECONDS);
		return source;
	}
}
