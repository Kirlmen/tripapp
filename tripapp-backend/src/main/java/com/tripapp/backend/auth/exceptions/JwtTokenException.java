package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * Common/not specified token exception
 */
public class JwtTokenException extends GeneralException {
	public JwtTokenException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
