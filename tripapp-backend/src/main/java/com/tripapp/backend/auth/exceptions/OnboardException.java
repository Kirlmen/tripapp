package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * Onboarding fail exception. No particular cause of this. If the columns are not updated in DB, this exception will be thrown.
 */
public class OnboardException extends GeneralException {
	public OnboardException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
