package com.tripapp.backend.auth.security;

import lombok.Getter;

/**
 * A Principal Converter. Created due to Authentication getName pulls the sub claim.
 * To convert principal.getName to the name claim, we use this converter.
 * @see CustomJwtAuthenticationConverter
 */
@Getter
public class CustomPrincipal {
	public String name;

	 public CustomPrincipal(String name) {
		this.name = name != null ? name : "Unknown";
	}
}
