package com.example.RideConnect.common.logging;

import java.util.UUID;

public class ErrorMessages {

  private ErrorMessages() {}

  public static final class VALIDATION {

    private VALIDATION() {}

    public static String DUPLICATE_EMAIL(String email) {
      return "Email already registered: " + email;
    }

    public static String DUPLICATE_CIN(String cin) {
      return "CIN already registered: " + cin;
    }

    public static String INVALID_LICENSE(UUID id) {
      return "Driver must have a valid license number. userId=" + id;
    }

    public static String INVALID_SALARY(UUID id) {
      return "Admin must have a positive salary defined. userId=" + id;
    }

    public static String INVALID_ROLE(UUID id) {
      return "User must have at least one role assigned. userId=" + id;
    }

    public static String ILLEGAL_DELETE(UUID id) {
      return "Cannot perform this operation a deleted user. userId=" + id;
    }

    public static String ILLEGAL_SUSPEND(UUID id) {
      return "Cannot perform this operation a suspended user. userId=" + id;
    }
  }

  public static final class PERMESSION {

    private PERMESSION() {}

    public static String NON_DRIVER_VALIDATION(String role) {
      return "validateDriver() called on non-driver user. Role=" + role;
    }

    public static String NON_ADMIN_VALIDATION(String role) {
      return "validateAdmin() called on non-admin user. Role=" + role;
    }
  }

  public static final class USER {

    private USER() {}

    public static String NOT_FOUND(String email) {
      return "No account found with email: " + email;
    }
  }
}
