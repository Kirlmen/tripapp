package com.tripapp.backend.trips;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * Exception thrown when trip CRUD operations fail.
 * Wraps the underlying error with a specific error code.
 */
public class TripsCrudException extends GeneralException {
	/**
	 * Creates a new TripsCrudException.
	 *
	 * @param errorCode the error code
	 * @param args additional error message arguments
	 */
	public TripsCrudException(ErrorCode errorCode, Object... args) {
		super(errorCode, args);
	}
}
