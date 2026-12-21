package com.ai.loan.origination.system.util.web;

/** Standard error response body for resource-level errors (e.g. 404, 409). */
public record ErrorResponse(int status, String error, String message) {}
