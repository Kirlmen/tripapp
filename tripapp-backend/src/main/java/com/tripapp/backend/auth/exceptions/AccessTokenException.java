package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

public class AccessTokenException extends GeneralException {
	public AccessTokenException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
