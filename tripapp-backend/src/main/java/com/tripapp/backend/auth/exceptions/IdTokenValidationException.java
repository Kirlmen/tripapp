package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * OIDC token exceptions that the provider returns to our servers. Mostly from the validations of the token.
 */
public class IdTokenValidationException extends GeneralException {
	public IdTokenValidationException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
