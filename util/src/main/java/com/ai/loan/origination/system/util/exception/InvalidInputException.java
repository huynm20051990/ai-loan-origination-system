package com.ai.loan.origination.system.util.exception;

import java.util.List;

public class InvalidInputException extends RuntimeException {

    private final List<FieldError> errors;

    public record FieldError(String field, String message) {}

    public InvalidInputException(String message, List<FieldError> errors) {
        super(message);
        this.errors = List.copyOf(errors);
    }

    public InvalidInputException(String message) {
        this(message, List.of());
    }

    public List<FieldError> getErrors() {
        return errors;
    }
}
