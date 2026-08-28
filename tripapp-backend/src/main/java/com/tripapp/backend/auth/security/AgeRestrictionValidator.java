package com.tripapp.backend.auth.security;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.Period;

/**
 * A annotation builder to make sure that the field accepts only 18+ users.
 */
public class AgeRestrictionValidator implements ConstraintValidator<AgeRestriction, LocalDate> {

	@Override
	public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
		if(value == null){
			return true;
		}
		LocalDate currentDate = LocalDate.now();
		int age = Period.between(value, currentDate).getYears();

		return age >= 18;
	}

	@Override
	public void initialize(AgeRestriction constraintAnnotation) {
		ConstraintValidator.super.initialize(constraintAnnotation);
	}
}
