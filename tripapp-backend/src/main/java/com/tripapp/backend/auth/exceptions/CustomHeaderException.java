package com.tripapp.backend.auth.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

/**
 * Custom header exception throws from the validation of the two headers. 1: X-Tripapp-Nonce 2: X-Tripapp-Version.
 * @see com.tripapp.backend.auth.config.CustomHeaderFilter
 */
public class CustomHeaderException extends GeneralException {
  public CustomHeaderException(ErrorCode errorCode, Object... args) {
    super(errorCode, args);
  }
}