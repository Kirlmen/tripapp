package com.tripapp.backend.auth.security;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ProviderIDValidator implements ConstraintValidator<ProviderID, String> {

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if(value == null){
			return true;
		}
		return value.matches("^(?:tusr_)?(?:[0-9]{6}\\.[a-f0-9]{32}\\.[0-9]{4}|[0-9]{21})$");
	}

	@Override
	public void initialize(ProviderID constraintAnnotation) {
		ConstraintValidator.super.initialize(constraintAnnotation);
	}
}
