package com.example.RideConnect.api.exception;

import com.example.RideConnect.common.logging.LogMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

/**
 * GloablExceptionHandler -intercepts all unhandled exceptions before they reach the client and maps
 * them to consistent ErrorResponse objects.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(UserNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleUserNotFound(
      UserNotFoundException ex, HttpServletRequest request) {
    log.warn("HANDLER_NOT_FOUND path={} message={}", request.getRequestURI(), ex.getMessage());

    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(
            ErrorResponse.of(
                HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), request.getRequestURI()));
  }

  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<ErrorResponse> handleBadRequest(
      BadRequestException ex, HttpServletRequest request) {

    log.warn("HANDLER_BAD_REQUEST path={} message={}", request.getRequestURI(), ex.getMessage());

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

    log.warn("HANDLER_UNREADABLE_BODY path={} error={}", request.getRequestURI(), ex.getMessage());

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(
            ErrorResponse.of(
                HttpStatus.BAD_REQUEST,
                "MALFORMED_REQUEST",
                "Request body is malformed or contains invalid field types.",
                /*
                 * WHY not include ex.getMessage() here?
                 *
                 * Jackson's error messages contain internal class names:
                 * "Cannot deserialize value of type `java.util.HashSet`..."
                 * That's an implementation detail — we never expose it to clients.
                 * A clean generic message is always safer and more professional.
                 */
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

    log.warn("HANDLER_TYPE_MISMATCH path={} message={}", request.getRequestURI(), message);

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(
            ErrorResponse.of(
                HttpStatus.BAD_REQUEST, "TYPE_MISMATCH", message, request.getRequestURI()));
  }

  @ExceptionHandler(AuthorizationDeniedException.class)
  public ResponseEntity<ErrorResponse> handleAccessDenied(
      AuthorizationDeniedException ex, HttpServletRequest request) {
    log.warn("HANDLER_ACCESS_DENIED path={} error={}", request.getRequestURI(), ex.getMessage());

    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .body(
            ErrorResponse.of(
                HttpStatus.FORBIDDEN,
                "FORBIDDEN",
                "You do not have permission to perform this action.",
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
    log.error(
        "HANDLER_UNEXPECTED_ERROR path={} error={}", request.getRequestURI(), ex.getMessage(), ex);

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(
            ErrorResponse.of(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                "An unexpected error occurred. Please try again later.",
                request.getRequestURI()));
  }

  @ExceptionHandler(NoHandlerFoundException.class)
  public ResponseEntity<ErrorResponse> handleNoHandlerFound(
      NoHandlerFoundException ex, HttpServletRequest request) {

    log.warn(
        "HANDLER_ROUTE_NOT_FOUND method={} path={}", ex.getHttpMethod(), request.getRequestURI());

    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(
            ErrorResponse.of(
                HttpStatus.NOT_FOUND,
                "ROUTE_NOT_FOUND",
                "No endpoint found for " + ex.getHttpMethod() + " " + request.getRequestURI(),
                request.getRequestURI()));
  }
}
