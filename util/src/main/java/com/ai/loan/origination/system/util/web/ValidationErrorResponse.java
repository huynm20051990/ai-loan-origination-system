package com.ai.loan.origination.system.util.web;

import java.util.List;

public record ValidationErrorResponse(
        int status,
        String error,
        List<FieldViolation> violations
) {
    public record FieldViolation(String field, String message) {}
}
