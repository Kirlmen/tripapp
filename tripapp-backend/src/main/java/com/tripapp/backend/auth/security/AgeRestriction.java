package com.tripapp.backend.auth.security;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = AgeRestrictionValidator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface AgeRestriction {
	String message() default "User must be 18y.old or older.";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};

}
