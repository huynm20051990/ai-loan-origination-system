package com.ai.loan.origination.system.util.web;

import com.ai.loan.origination.system.util.exception.InvalidInputException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String BASE_TYPE_URI = "https://api.ailoanorigination.com/errors/";

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<ProblemDetail> handleInvalidInputException(
            InvalidInputException ex, HttpServletRequest request) {

        log.error("InvalidInputException at [{}] {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMessage(), ex);

        String className = ex.getClass().getSimpleName();
        String title = toTitleCase(className);
        String slug = toKebabCase(className);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        problem.setTitle(title);
        problem.setType(URI.create(BASE_TYPE_URI + slug));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now().toString());

        String traceId = MDC.get("traceId");
        if (traceId != null) {
            problem.setProperty("traceId", traceId);
        }

        if (!ex.getErrors().isEmpty()) {
            problem.setProperty("errors", ex.getErrors());
        }

        return ResponseEntity.unprocessableEntity().body(problem);
    }

    /**
     * Splits a PascalCase class name (with optional "Exception" suffix stripped) into
     * space-separated title-cased words.
     * "InvalidInputException" → "Invalid Input"
     */
    private static String toTitleCase(String className) {
        String base = className.endsWith("Exception")
                ? className.substring(0, className.length() - "Exception".length())
                : className;
        return base.replaceAll("([A-Z])", " $1").trim();
    }

    /**
     * Converts a PascalCase class name (with optional "Exception" suffix stripped) to
     * a lowercase kebab-case slug.
     * "InvalidInputException" → "invalid-input"
     */
    private static String toKebabCase(String className) {
        String base = className.endsWith("Exception")
                ? className.substring(0, className.length() - "Exception".length())
                : className;
        return base.replaceAll("([A-Z])", "-$1").toLowerCase().replaceFirst("^-", "");
    }
}
