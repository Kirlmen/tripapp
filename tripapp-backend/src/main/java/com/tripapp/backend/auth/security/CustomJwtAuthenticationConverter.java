package com.tripapp.backend.auth.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.security.Principal;

/**
 * Converter class to convert the jwt's {@code name} claim to {@linkplain java.security.Principal}
 * object's {@link Principal#getName()} field.
 * @see CustomPrincipal
 * @author Volkan Bayrak
 */
public class CustomJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

	private final JwtAuthenticationConverter delegate;

	public CustomJwtAuthenticationConverter(JwtAuthenticationConverter delegate) {
		this.delegate = delegate;
	}

	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		JwtAuthenticationToken token = (JwtAuthenticationToken) delegate.convert(jwt);

		String name = jwt.getClaimAsString("name");

		CustomPrincipal principal = new CustomPrincipal(name);
		return new JwtAuthenticationToken(jwt, token.getAuthorities(), token.getName()){
			@Override
			public Object getDetails() {
				return principal;
			}
		};
	}


}
