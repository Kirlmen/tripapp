package com.tripapp.backend.shared.exception;

public class EntityDeleteException extends GeneralException {
	public EntityDeleteException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}

