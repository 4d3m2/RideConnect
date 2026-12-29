package com.example.RideConnect.api.exception;

import com.example.RideConnect.common.logging.ErrorMessages;
import com.example.RideConnect.common.logging.LogMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import javax.naming.AuthenticationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

/**
 * Intercepts all unhandled exceptions before they reach the client and maps them to consistent
 * ErrorResponse objects.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(UserNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleUserNotFound(
      UserNotFoundException ex, HttpServletRequest request) {
    log.warn(LogMessages.HANDLER.NOT_FOUND(request.getRequestURI(), ex.getMessage()));

    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(
            ErrorResponse.of(
                HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), request.getRequestURI()));
  }

  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<ErrorResponse> handleBadRequest(
      BadRequestException ex, HttpServletRequest request) {

    log.warn(LogMessages.HANDLER.BAD_REQUEST(request.getRequestURI(), ex.getMessage()));

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(
            ErrorResponse.of(
                HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage(), request.getRequestURI()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationFailure(
      MethodArgumentNotValidException ex, HttpServletRequest request) {

    List<ErrorResponse.FieldError> fieldErrors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(
                fieldError ->
                    new ErrorResponse.FieldError(
                        fieldError.getField(), fieldError.getDefaultMessage()))
            .toList();

    log.warn(
        LogMessages.VALIDATION.INVALID_REQUEST(fieldErrors.size()) + " path={}",
        request.getRequestURI());

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(ErrorResponse.ofValidation(request.getRequestURI(), fieldErrors));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleUnreadableMessage(
      HttpMessageNotReadableException ex, HttpServletRequest request) {

    log.warn(
        LogMessages.HANDLER.UNREADABLE_BODY(
            request.getRequestURI(), "Invalid JSON or unsupported field"));

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(
            ErrorResponse.of(
                HttpStatus.BAD_REQUEST,
                "MALFORMED_REQUEST",
                ErrorMessages.GENERAL.MALFORMED_REQUEST(),
                request.getRequestURI()));
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatch(
      MethodArgumentTypeMismatchException ex, HttpServletRequest request) {

    String message =
        String.format(
            "Parameter '%s' must be of type %s",
            ex.getName(),
            ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");

    log.warn(LogMessages.HANDLER.TYPE_MISMATCH(request.getRequestURI(), message));

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(
            ErrorResponse.of(
                HttpStatus.BAD_REQUEST, "TYPE_MISMATCH", message, request.getRequestURI()));
  }

  @ExceptionHandler(AuthorizationDeniedException.class)
  public ResponseEntity<ErrorResponse> handleAccessDenied(
      AuthorizationDeniedException ex, HttpServletRequest request) {
    log.warn(LogMessages.HANDLER.ACCESS_DENIED(request.getRequestURI(), ex.getMessage()));

    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .body(
            ErrorResponse.of(
                HttpStatus.FORBIDDEN,
                "FORBIDDEN",
                ErrorMessages.AUTHORIZATION.FORBIDDEN(),
                request.getRequestURI()));
  }

  @ExceptionHandler({BadCredentialsException.class, AuthenticationException.class})
  public ResponseEntity<ErrorResponse> handleAuthenticationException(
      Exception ex, HttpServletRequest request) {
    log.warn(
        LogMessages.HANDLER.AUTH_FAILED(request.getRequestURI(), ex.getClass().getSimpleName()));
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(
            ErrorResponse.of(
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                ErrorMessages.AUTH.INVALID_CREDENTIALS(),
                request.getRequestURI()));
  }

  /**
   * Handles: authenticated user with disabled/locked account.
   *
   * <p>DisabledException → user.isEnabled() = false (PENDING, not verified) LockedException →
   * user.isAccountNonLocked() = false (SUSPENDED, DELETED)
   *
   * <p>WHY separate from BadCredentialsException? These are different scenarios requiring different
   * user actions: Disabled → "Please verify your email first" Locked → "Your account has been
   * suspended. Contact support."
   *
   * <p>Both return 401 but with actionable messages.
   */
  @ExceptionHandler(DisabledException.class)
  public ResponseEntity<ErrorResponse> handleDisabledException(
      DisabledException ex, HttpServletRequest request) {

    log.warn(LogMessages.HANDLER.ACCOUNT_DISABLED(request.getRequestURI()));
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(
            ErrorResponse.of(
                HttpStatus.UNAUTHORIZED,
                "ACCOUNT_NOT_VERIFIED",
                ErrorMessages.AUTH.ACCOUNT_PENDING_VERIFICATION(),
                request.getRequestURI()));
  }

  @ExceptionHandler(LockedException.class)
  public ResponseEntity<ErrorResponse> handleLockedException(
      LockedException ex, HttpServletRequest request) {

    log.warn(LogMessages.HANDLER.ACCOUNT_LOCKED(request.getRequestURI()));

    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(
            ErrorResponse.of(
                HttpStatus.UNAUTHORIZED,
                "ACCOUNT_SUSPENDED",
                ErrorMessages.AUTH.ACCOUNT_SUSPENDED(),
                request.getRequestURI()));
  }

  @ExceptionHandler(UnauthorizedException.class)
  public ResponseEntity<ErrorResponse> handleUnauthorizedException(
      UnauthorizedException ex, HttpServletRequest request) {

    log.warn(LogMessages.HANDLER.UNAUTHORIZED(request.getRequestURI(), ex.getMessage()));

    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .body(
            ErrorResponse.of(
                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage(), request.getRequestURI()));
  }

  @ExceptionHandler(com.example.RideConnect.account.directory.InvalidDirectoryQuery.class)
  public ResponseEntity<ErrorResponse> invalidDirectoryQuery(HttpServletRequest request) {
    return ResponseEntity.badRequest()
        .body(
            ErrorResponse.of(
                HttpStatus.BAD_REQUEST,
                "INVALID_DIRECTORY_QUERY",
                "Invalid directory parameters.",
                request.getRequestURI()));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGenericException(
      Exception ex, HttpServletRequest request) {

    /*
     * The second argument 'ex' tells SLF4J to append the full stack trace.
     * This is the ONLY place in the app where we log full stack traces —
     * because these are genuinely unexpected failures.
     */
    log.error("Unhandled request error type={}", ex.getClass().getSimpleName());

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(
            ErrorResponse.of(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                ErrorMessages.GENERAL.UNEXPECTED_ERROR(),
                request.getRequestURI()));
  }

  @ExceptionHandler(NoHandlerFoundException.class)
  public ResponseEntity<ErrorResponse> handleNoHandlerFound(
      NoHandlerFoundException ex, HttpServletRequest request) {

    log.warn(LogMessages.HANDLER.ROUTE_NOT_FOUND(ex.getHttpMethod(), request.getRequestURI()));

    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(
            ErrorResponse.of(
                HttpStatus.NOT_FOUND,
                "ROUTE_NOT_FOUND",
                ErrorMessages.GENERAL.ROUTE_NOT_FOUND(ex.getHttpMethod(), request.getRequestURI()),
                request.getRequestURI()));
  }

  @ExceptionHandler(LimiterUnavailableException.class)
  public ResponseEntity<ErrorResponse> limiterUnavailable(HttpServletRequest request) {
    return ResponseEntity.status(503)
        .header(HttpHeaders.RETRY_AFTER, "5")
        .body(
            ErrorResponse.of(
                HttpStatus.SERVICE_UNAVAILABLE,
                "TEMPORARILY_UNAVAILABLE",
                "Please try again later.",
                request.getRequestURI()));
  }

  @ExceptionHandler(TooManyRequestsException.class)
  public ResponseEntity<ErrorResponse> handleTooManyRequests(
      TooManyRequestsException ex, HttpServletRequest request) {
    log.warn(LogMessages.HANDLER.RATE_LIMITED(request.getRequestURI(), ex.getRetryAfterSeconds()));

    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
        .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
        .body(
            ErrorResponse.of(
                HttpStatus.TOO_MANY_REQUESTS,
                "TOO_MANY_REQUESTS",
                ex.getMessage(),
                request.getRequestURI()));
  }
}
