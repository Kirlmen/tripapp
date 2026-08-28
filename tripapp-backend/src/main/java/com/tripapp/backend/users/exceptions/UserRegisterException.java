package com.tripapp.backend.users.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * If saving the user fails in DAO/Repository level, this exception will be thrown.
 */
public class UserRegisterException extends GeneralException {
	public UserRegisterException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
