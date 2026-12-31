package com.example.RideConnect.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null) return true;

    int size = value.codePointCount(0, value.length());
    String lower = value.toLowerCase(java.util.Locale.ROOT);
    return size >= 15
        && size <= 128
        && !lower.contains("rideconnect")
        && !lower.contains("ride connect")
        && value.codePoints().distinct().limit(2).count() > 1;
  }
}
