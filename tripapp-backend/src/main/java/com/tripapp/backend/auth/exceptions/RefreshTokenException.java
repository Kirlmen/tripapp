package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * Common/Not specified exception for refresh tokens. {@link ErrorCode} holds the specified codes for this exception.
 * @see ErrorCode
 */
public class RefreshTokenException extends GeneralException {
  public RefreshTokenException(ErrorCode errorCode, Object... args) {
    super(errorCode, args);
  }
}
