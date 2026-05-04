package com.example.RideConnect.api.exception;

import com.example.RideConnect.common.logging.ErrorMessages;
import java.util.UUID;

public class UserNotFoundException extends RuntimeException {

  public UserNotFoundException(UUID id) {
    super(ErrorMessages.USER.NOT_FOUND_BY_ID(id));
  }

  public UserNotFoundException(String field, String value) {
    super(ErrorMessages.USER.NOT_FOUND_BY_FIELD(field, value));
  }
}
