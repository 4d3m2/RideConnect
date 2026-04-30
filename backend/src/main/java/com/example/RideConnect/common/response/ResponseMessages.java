package com.example.RideConnect.common.response;

public class ResponseMessages {

  private ResponseMessages() {}

  public static final class VALIDATION {

    private VALIDATION() {}

    public static String VALIDATION_FAILED() {
      return "Request validation failed. See 'fieldErrors' for details";
    }

    public static String REQUIRED_AUTHENTICATION() {
      return "Authentication required. Please provide valid credentials.";
    }
  }

  public static final class AUTHENTICATION {

    private AUTHENTICATION() {}

    public static String REQUIRED() {
      return "Authentication required. Please provide valid credentials.";
    }
  }

  public static final class AUTHORIZATION {

    private AUTHORIZATION() {}

    public static String FORBIDDEN() {
      return "You do not have permission to perform this action.";
    }
  }
}
