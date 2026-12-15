package com.carexpense.api.common;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Consistent response returned for API errors")
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        ErrorCode code,
        String message,
        String path,
        List<FieldError> fieldErrors) {
    public ApiErrorResponse {
        fieldErrors = List.copyOf(fieldErrors);
    }

    @Schema(description = "Validation error for a request field")
    public record FieldError(String field, String message) {
    }

    public enum ErrorCode {
        VALIDATION_FAILED,
        BAD_REQUEST,
        NOT_FOUND,
        CONFLICT,
        UNAUTHORIZED,
        FORBIDDEN,
        INTERNAL_ERROR
    }
}
