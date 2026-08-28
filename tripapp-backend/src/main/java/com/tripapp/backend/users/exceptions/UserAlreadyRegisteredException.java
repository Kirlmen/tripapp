package com.tripapp.backend.users.exceptions;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

public class UserAlreadyRegisteredException extends GeneralException {
  public UserAlreadyRegisteredException(ErrorCode errorCode, Object... args) {
    super(errorCode, args);
  }
}
