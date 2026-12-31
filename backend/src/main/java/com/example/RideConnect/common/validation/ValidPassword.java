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
      "Use 15 to 128 characters. Avoid the service name and single-character repetitions.";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
