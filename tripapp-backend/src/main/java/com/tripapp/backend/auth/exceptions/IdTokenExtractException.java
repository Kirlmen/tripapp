package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * OIDC Token data extraction exception. Apple doesn't send the name and email claims after the first time, so it needed a different treatment.
 */
public class IdTokenExtractException extends GeneralException {
  public IdTokenExtractException(ErrorCode errorCode, Object... args) {
    super(errorCode, args);
  }
}
