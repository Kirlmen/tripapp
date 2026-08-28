package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * Authentication exception that can throw on the Provider (Social Login) level.
 */
public class AuthProviderException extends GeneralException {
	public AuthProviderException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
