package com.tripapp.backend.shared.exception;

/**
 * This class is designed to work with an {@link ErrorCode} enumeration that defines error types,
 * their associated HTTP status codes, and message keys for internationalization support.
 * <p>
 * The exception allows passing additional arguments which will used formatting the error message in the given language i18n.
 * <p>
 * This exception is commonly extended by domain-specific exceptions to represent various
 * application-level error conditions.
 * @author Volkan Bayrak
 */
public class GeneralException extends RuntimeException {
	private final ErrorCode errorCode;
	private final Object[] args;


	public GeneralException(ErrorCode errorCode, Object... args) {
		super(errorCode.getCode());
		this.errorCode = errorCode;
		this.args = args;
	}

	public GeneralException(ErrorCode errorCode) {
		super(errorCode.getCode());
		this.errorCode = errorCode;
		this.args = new Object[0];
	}

	public ErrorCode getErrorCode() {return errorCode;}

	public Object[] getArgs() {return args;}

}

