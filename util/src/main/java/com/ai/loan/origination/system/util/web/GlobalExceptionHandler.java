package com.ai.loan.origination.system.util.web;

import com.ai.loan.origination.system.util.exception.ConflictException;
import com.ai.loan.origination.system.util.exception.ForbiddenException;
import com.ai.loan.origination.system.util.exception.InvalidInputException;
import com.ai.loan.origination.system.util.exception.InvalidStateTransitionException;
import com.ai.loan.origination.system.util.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.databind.exc.InvalidFormatException;

/**
 * Single {@code @RestControllerAdvice} for the whole system; maps shared exceptions to HTTP
 * responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  /** Handles unreadable request bodies, returning enum value hints when applicable. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ValidationErrorResponse> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex) {

    Throwable cause = ex.getCause();
    while (cause != null && !(cause instanceof InvalidFormatException)) {
      cause = cause.getCause();
    }
    if (cause instanceof InvalidFormatException ife && ife.getTargetType().isEnum()) {
      String field = ife.getPath().isEmpty() ? "unknown" : ife.getPath().get(0).getPropertyName();
      String validValues =
          String.join(
              ", ",
              Arrays.stream(ife.getTargetType().getEnumConstants())
                  .map(Object::toString)
                  .toArray(String[]::new));
      return ResponseEntity.badRequest()
          .body(
              new ValidationErrorResponse(
                  400,
                  "Bad Request",
                  List.of(
                      new ValidationErrorResponse.FieldViolation(
                          field, "must be one of " + validValues))));
    }

    return ResponseEntity.badRequest()
        .body(new ValidationErrorResponse(400, "Bad Request", List.of()));
  }

  /** Handles bean validation failures, collecting all field-level violations. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ValidationErrorResponse> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex) {

    List<ValidationErrorResponse.FieldViolation> violations =
        ex.getBindingResult().getFieldErrors().stream()
            .map(
                fe ->
                    new ValidationErrorResponse.FieldViolation(
                        fe.getField(),
                        Objects.requireNonNullElse(fe.getDefaultMessage(), "invalid value")))
            .toList();

    return ResponseEntity.badRequest()
        .body(new ValidationErrorResponse(400, "Bad Request", violations));
  }

  /** Handles forbidden access attempts, returning HTTP 403 with a plain error message. */
  @ExceptionHandler(ForbiddenException.class)
  public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException ex) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .body(
            new ErrorResponse(
                403, "Forbidden", Objects.requireNonNullElse(ex.getMessage(), "forbidden")));
  }

  /** Handles conflicts with current resource state, returning HTTP 409. */
  @ExceptionHandler(ConflictException.class)
  public ResponseEntity<ErrorResponse> handleConflict(ConflictException ex) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(
            new ErrorResponse(
                409, "Conflict", Objects.requireNonNullElse(ex.getMessage(), "conflict")));
  }

  /** Handles missing resource lookups, returning HTTP 404. */
  @ExceptionHandler(ResourceNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(
            new ErrorResponse(
                404, "Not Found", Objects.requireNonNullElse(ex.getMessage(), "not found")));
  }

  /** Handles invalid state machine transitions, returning HTTP 422. */
  @ExceptionHandler(InvalidStateTransitionException.class)
  public ResponseEntity<ErrorResponse> handleInvalidStateTransition(
      InvalidStateTransitionException ex) {
    return ResponseEntity.unprocessableEntity()
        .body(
            new ErrorResponse(
                422,
                "Unprocessable Entity",
                Objects.requireNonNullElse(ex.getMessage(), "invalid state transition")));
  }

  /** Handles domain validation failures with field-level violation details, returning HTTP 400. */
  @ExceptionHandler(InvalidInputException.class)
  public ResponseEntity<ValidationErrorResponse> handleInvalidInputException(
      InvalidInputException ex, HttpServletRequest request) {

    log.warn(
        "InvalidInputException at [{}] {}: {}",
        request.getMethod(),
        request.getRequestURI(),
        ex.getMessage());

    List<ValidationErrorResponse.FieldViolation> violations =
        ex.getErrors().stream()
            .map(e -> new ValidationErrorResponse.FieldViolation(e.field(), e.message()))
            .toList();

    return ResponseEntity.badRequest()
        .body(new ValidationErrorResponse(400, "Bad Request", violations));
  }

  /**
   * Handles 5xx responses from downstream services, returning HTTP 502 Bad Gateway to signal an
   * upstream failure.
   */
  @ExceptionHandler(HttpServerErrorException.class)
  public ResponseEntity<ErrorResponse> handleDownstreamServerError(HttpServerErrorException ex) {
    log.error("Downstream service returned {}: {}", ex.getStatusCode(), ex.getMessage());
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
        .body(new ErrorResponse(502, "Bad Gateway", "A downstream service returned an error"));
  }

  /**
   * Handles downstream service connectivity failures (connection refused, timeout), returning HTTP
   * 503 Service Unavailable.
   */
  @ExceptionHandler(ResourceAccessException.class)
  public ResponseEntity<ErrorResponse> handleDownstreamUnavailable(ResourceAccessException ex) {
    log.error("Downstream service unreachable: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(new ErrorResponse(503, "Service Unavailable", "A downstream service is unreachable"));
  }

  /**
   * Catch-all handler for any unhandled exception, returning HTTP 500 Internal Server Error so that
   * clients always receive a structured response.
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
    log.error("Unhandled exception at [{} {}]", request.getMethod(), request.getRequestURI(), ex);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(new ErrorResponse(500, "Internal Server Error", "An unexpected error occurred"));
  }
}
