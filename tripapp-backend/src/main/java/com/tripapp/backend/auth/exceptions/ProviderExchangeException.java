package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * Will be thrown if an exception occurs on the exchange code for tokens with the Google/Apple.
 */
public class ProviderExchangeException extends GeneralException {
	public ProviderExchangeException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
