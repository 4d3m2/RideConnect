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

    public static String DUPLICATE_CIN() {
      return "CIN already registered.";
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

    public static String MISSING_PROVIDER_ID(String providerName, UUID userId) {
      return "OAuth2 account must have a providerId. provider="
          + providerName
          + " userId="
          + userId;
    }

    public static String MISSING_PASSWORD(UUID userId) {
      return "Local account must have a password. userId=" + userId;
    }

    public static String ILLEGAL_DELETE(UUID id) {
      return "Cannot perform this operation on a deleted user. userId=" + id;
    }

    public static String ILLEGAL_SUSPEND(UUID id) {
      return "Cannot perform this operation on a suspended user. userId=" + id;
    }

    public static String VALIDATION_FAILED() {
      return "Request validation failed. See 'fieldErrors' for details";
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

    public static String NOT_FOUND_BY_EMAIL(String email) {
      return "No account found with email: " + email;
    }

    public static String NOT_FOUND_BY_ID(UUID id) {
      return "User not found with id: " + id;
    }

    public static String NOT_FOUND_BY_FIELD(String field, String value) {
      return "User not found with " + field + ": " + value;
    }

    public static String PROFILE_COMPLETE(UUID userId) {
      return "Profile is already complete. userId= " + userId;
    }

    public static String PROFILE_NON_COMPLETE(UUID userId) {
      return "Profile is incomplete. Please complete your profile first. userId=" + userId;
    }
  }

  public static final class AUTH {

    private AUTH() {}

    public static String NON_LOCAL_ACCOUNT_OPERATION(String providerName, UUID userId) {
      return "This operation requires a local account. User authenticates via "
          + providerName
          + " to log in. userId="
          + userId;
    }

    public static String OAUTH_ACCOUNT_CREDENTIAL_LOGIN_ATTEMPT(String providerName, UUID userId) {
      return "This account was created with "
          + providerName
          + " sign-in. Please use "
          + providerName
          + " to log in. userId="
          + userId;
    }

    public static String INVALID_CREDENTIALS() {
      return "Invalid email or password.";
    }

    public static String ACCOUNT_NOT_ACTIVE() {
      return "Your account is not active.";
    }

    public static String ACCOUNT_PENDING_VERIFICATION() {
      return "Please verify your email address before logging in. Check your inbox for the verification link.";
    }

    public static String ACCOUNT_SUSPENDED() {
      return "Your account has been suspended. Please contact support.";
    }

    public static String REFRESH_TOKEN_EXPIRED() {
      return "Refresh token has expired. Please log in again.";
    }

    public static String INVALID_REFRESH_TOKEN() {
      return "Invalid refresh token.";
    }

    public static String AUTHORIZATION_TOKEN_EMPTY() {
      return "Authorization token is empty.";
    }

    public static String ACCESS_TOKEN_EXPIRED() {
      return "Access token has expired. Please refresh your token.";
    }

    public static String INVALID_ACCESS_TOKEN() {
      return "Invalid authorization token.";
    }

    public static String SECURITY_EVENT_DETECTED() {
      return "Security event detected. Please log in again.";
    }

    public static String USER_ACCOUNT_NOT_FOUND() {
      return "User account not found.";
    }

    public static String LOGOUT_SUCCESS() {
      return "Logged out successfully.";
    }

    public static String PASSWORD_CHANGE_SUCCESS() {
      return "Password changed successfully. Please log in again.";
    }

    public static String PASSWORD_CHANGE_INCORRECT_CURRENT() {
      return "Current password is incorrect.";
    }

    public static String PASSWORD_RESET_REQUESTED() {
      return "If an account with that email exists, you will receive a password reset link shortly.";
    }

    public static String PASSWORD_RESET_LINK_INVALID() {
      return "Password reset link is invalid or has expired.";
    }

    public static String PASSWORD_RESET_SUCCESS() {
      return "Password reset successfully. Please log in with your new password.";
    }

    public static String VERIFICATION_LINK_INVALID() {
      return "Verification link is invalid or has expired.";
    }

    public static String REGISTRATION_SUCCESS() {
      return "Registration successful. Please check your email to verify your account.";
    }

    public static String EMAIL_VERIFIED_SUCCESS() {
      return "Email verified successfully. You can now log in.";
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

  public static final class GENERAL {

    private GENERAL() {}

    public static String UNEXPECTED_ERROR() {
      return "An unexpected error occurred. Please try again later.";
    }

    public static String MALFORMED_REQUEST() {
      return "Request body is malformed or contains invalid field types.";
    }

    public static String TYPE_MISMATCH(String name, String type) {
      return "Parameter '" + name + "' must be of type " + type;
    }

    public static String ROUTE_NOT_FOUND(String method, String path) {
      return "No endpoint found for " + method + " " + path;
    }
  }

  public static final class RATE_LIMIT {
    private RATE_LIMIT() {}

    public static String EMAIL_REQUIRED() {
      return "EMAIL scope requires an 'email' query parameter on this endpoint";
    }

    public static String AUTHENTICATED_REQUEST() {
      return "USER_ID scope requires an authenticated request";
    }

    public static String AUTHENTICATED_USER() {
      return "USER_ID scope requires an AuthenticatedUser principal";
    }
  }
}
