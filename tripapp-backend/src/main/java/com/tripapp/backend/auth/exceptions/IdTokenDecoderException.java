package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

public class IdTokenDecoderException extends GeneralException {
	public IdTokenDecoderException(ErrorCode code, Object...args) {
		super(code,args);
	}
}
