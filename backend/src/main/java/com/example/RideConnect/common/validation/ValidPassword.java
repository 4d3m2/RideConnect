package com.example.RideConnect.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Documented
@Constraint(validatedBy = PasswordValidator.class)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

  String message() default
      "Password must be contain at least one uppercase letter, one lowercase letter, and one digit";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
