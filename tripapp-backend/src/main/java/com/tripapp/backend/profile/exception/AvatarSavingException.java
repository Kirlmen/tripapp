package com.tripapp.backend.profile.exception;

import com.tripapp.backend.shared.exception.ErrorCode;
import com.tripapp.backend.shared.exception.GeneralException;

public class AvatarSavingException extends GeneralException {
  public AvatarSavingException(ErrorCode errorCode, Object... args) {
    super(errorCode, args);
  }
}
