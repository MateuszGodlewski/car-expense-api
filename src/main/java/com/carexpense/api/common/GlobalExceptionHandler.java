package com.carexpense.api.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        var fieldErrors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiErrorResponse.FieldError(error.getField(), error.getDefaultMessage()))
                .toList();
        return response(HttpStatus.BAD_REQUEST, ApiErrorResponse.ErrorCode.VALIDATION_FAILED,
                "Request validation failed.", request, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception, HttpServletRequest request) {
        var fieldErrors = exception.getConstraintViolations().stream()
                .map(violation -> new ApiErrorResponse.FieldError(
                        violation.getPropertyPath().toString(), violation.getMessage()))
                .toList();
        return response(HttpStatus.BAD_REQUEST, ApiErrorResponse.ErrorCode.VALIDATION_FAILED,
                "Request validation failed.", request, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException exception, HttpServletRequest request) {
        var fieldErrors = List.of(new ApiErrorResponse.FieldError("request", "Request body is invalid."));
        return response(HttpStatus.BAD_REQUEST, ApiErrorResponse.ErrorCode.VALIDATION_FAILED,
                "Request validation failed.", request, fieldErrors);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(
            ResponseStatusException exception, HttpServletRequest request) {
        var status = HttpStatus.resolve(exception.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return response(status, codeFor(status), statusMessage(status), request, List.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(
            AuthenticationException exception, HttpServletRequest request) {
        return response(HttpStatus.UNAUTHORIZED, ApiErrorResponse.ErrorCode.UNAUTHORIZED,
                "Authentication is required.", request, List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException exception, HttpServletRequest request) {
        return response(HttpStatus.FORBIDDEN, ApiErrorResponse.ErrorCode.FORBIDDEN,
                "You do not have permission to perform this action.", request, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception exception, HttpServletRequest request) {
        LOGGER.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), exception);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, ApiErrorResponse.ErrorCode.INTERNAL_ERROR,
                "An unexpected error occurred.", request, List.of());
    }

    private ResponseEntity<ApiErrorResponse> response(HttpStatus status, ApiErrorResponse.ErrorCode code,
                                                       String message, HttpServletRequest request,
                                                       List<ApiErrorResponse.FieldError> fieldErrors) {
        var body = new ApiErrorResponse(Instant.now(clock), status.value(), status.getReasonPhrase(),
                code, message, request.getRequestURI(), fieldErrors);
        return ResponseEntity.status(status).body(body);
    }

    private static ApiErrorResponse.ErrorCode codeFor(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> ApiErrorResponse.ErrorCode.BAD_REQUEST;
            case NOT_FOUND -> ApiErrorResponse.ErrorCode.NOT_FOUND;
            case CONFLICT -> ApiErrorResponse.ErrorCode.CONFLICT;
            case UNAUTHORIZED -> ApiErrorResponse.ErrorCode.UNAUTHORIZED;
            case FORBIDDEN -> ApiErrorResponse.ErrorCode.FORBIDDEN;
            default -> ApiErrorResponse.ErrorCode.INTERNAL_ERROR;
        };
    }

    private static String statusMessage(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> "Request could not be processed.";
            case NOT_FOUND -> "Resource not found.";
            case CONFLICT -> "Request conflicts with the current resource state.";
            case UNAUTHORIZED -> "Authentication is required.";
            case FORBIDDEN -> "You do not have permission to perform this action.";
            default -> "An unexpected error occurred.";
        };
    }
}
