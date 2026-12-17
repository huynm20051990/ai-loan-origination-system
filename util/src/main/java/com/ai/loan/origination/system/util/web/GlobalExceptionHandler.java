package com.ai.loan.origination.system.util.web;

import com.ai.loan.origination.system.util.exception.InvalidInputException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.exc.InvalidFormatException;

import java.util.Arrays;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ValidationErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex) {

        Throwable cause = ex.getCause();
        while (cause != null && !(cause instanceof InvalidFormatException)) {
            cause = cause.getCause();
        }
        if (cause instanceof InvalidFormatException ife && ife.getTargetType().isEnum()) {
            String field = ife.getPath().isEmpty() ? "unknown" : ife.getPath().get(0).getPropertyName();
            String validValues = String.join(", ", Arrays.stream(ife.getTargetType().getEnumConstants())
                    .map(Object::toString)
                    .toArray(String[]::new));
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(400, "Bad Request",
                            List.of(new ValidationErrorResponse.FieldViolation(field, "must be one of " + validValues))));
        }

        return ResponseEntity.badRequest()
                .body(new ValidationErrorResponse(400, "Bad Request", List.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {

        List<ValidationErrorResponse.FieldViolation> violations = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fe -> new ValidationErrorResponse.FieldViolation(fe.getField(), fe.getDefaultMessage()))
                .toList();

        return ResponseEntity.badRequest()
                .body(new ValidationErrorResponse(400, "Bad Request", violations));
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<ValidationErrorResponse> handleInvalidInputException(
            InvalidInputException ex, HttpServletRequest request) {

        log.error("InvalidInputException at [{}] {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMessage(), ex);

        List<ValidationErrorResponse.FieldViolation> violations = ex.getErrors().stream()
                .map(e -> new ValidationErrorResponse.FieldViolation(e.field(), e.message()))
                .toList();

        return ResponseEntity.badRequest()
                .body(new ValidationErrorResponse(400, "Bad Request", violations));
    }


}
