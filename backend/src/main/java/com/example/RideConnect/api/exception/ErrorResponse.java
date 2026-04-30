package com.example.RideConnect.api.exception;

import com.example.RideConnect.common.response.ResponseMessages;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
    HttpStatus status,
    String error,
    String message,
    String path,
    LocalDateTime timestamp,
    List<FieldError> fieldErrors) {

  public static ErrorResponse of(HttpStatus status, String error, String message, String path) {
    return new ErrorResponse(status, error, message, path, LocalDateTime.now(), null);
  }

  public static ErrorResponse ofValidation(String path, List<FieldError> fieldErrors) {
    return new ErrorResponse(
        HttpStatus.BAD_REQUEST,
        "VALIDATION_FAILED",
        ResponseMessages.VALIDATION.VALIDATION_FAILED(),
        path,
        LocalDateTime.now(),
        fieldErrors);
  }

  public record FieldError(String field, String message) {}
}
