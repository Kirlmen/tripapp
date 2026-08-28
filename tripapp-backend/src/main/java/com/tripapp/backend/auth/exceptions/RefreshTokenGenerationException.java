package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

public class RefreshTokenGenerationException extends GeneralException {
	public RefreshTokenGenerationException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}

}
