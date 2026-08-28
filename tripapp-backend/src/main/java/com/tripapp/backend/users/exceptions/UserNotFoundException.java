package com.tripapp.backend.users.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

public class UserNotFoundException extends GeneralException {
  public UserNotFoundException(ErrorCode errorCode, Object... args) {
    super(errorCode, args);
  }
}
