package com.tripapp.backend.auth.security;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = ProviderIDValidator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER, ElementType.FIELD})
public @interface ProviderID {
	String message() default "Invalid providerId format";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
