package com.tripapp.backend.shared.exception;

public class InvalidAppVersionException extends GeneralException {
	public InvalidAppVersionException(ErrorCode errorCode) {
		super(errorCode);
	}
}
