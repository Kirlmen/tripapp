package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

public class AccessTokenGenerationException extends GeneralException {
	public AccessTokenGenerationException(ErrorCode code, Object...args) {
		super(code, args);
	}
}
