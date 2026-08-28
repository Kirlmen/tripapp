package com.tripapp.backend.shared.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Project level 404 exception. If a module/class/method is not reachable, this exception will be thrown.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends GeneralException {
	public ResourceNotFoundException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
