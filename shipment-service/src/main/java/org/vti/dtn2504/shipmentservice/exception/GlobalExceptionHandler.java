package org.vti.dtn2504.shipmentservice.exception;


import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.common.api.response.ErrorCode;
import org.vti.dtn2504.common.api.response.FieldErrorDto;

import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<?>> handleResourceNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {
        log.error("Resource not found: {}", ex.getMessage());

        ErrorCode errorCode = determineNotFoundErrorCode(ex.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ex.getMessage(), errorCode, request.getRequestURI()));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<?>> handleBusinessException(
            BusinessException ex, HttpServletRequest request) {
        log.error("Business exception: {}", ex.getMessage());

        ErrorCode errorCode = determineBusinessErrorCode(ex.getMessage());
        HttpStatus status = determineHttpStatus(errorCode);

        return ResponseEntity.status(status)
                .body(ApiResponse.error(ex.getMessage(), errorCode, request.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidationException(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldErrorDto> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new FieldErrorDto(error.getField(), error.getDefaultMessage()))
                .collect(Collectors.toList());

        log.error("Validation failed: {} errors", errors.size());

        ApiResponse<?> response = ApiResponse.validationError(errors);
        response.setPath(request.getRequestURI());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<?>> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        log.error("Access denied: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("Access denied", ErrorCode.FORBIDDEN, request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleGenericException(
            Exception ex, HttpServletRequest request) {
        log.error("Unexpected error: ", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("An unexpected error occurred",
                        ErrorCode.INTERNAL_SERVER_ERROR, request.getRequestURI()));
    }

    private ErrorCode determineNotFoundErrorCode(String message) {
        String lower = message.toLowerCase();
        if (lower.contains("shipper")) return ErrorCode.SHIPPER_NOT_FOUND;
        if (lower.contains("shipment")) return ErrorCode.SHIPMENT_NOT_FOUND;
        return ErrorCode.NOT_FOUND;
    }

    private ErrorCode determineBusinessErrorCode(String message) {
        String lower = message.toLowerCase();

        if (lower.contains("phone") && lower.contains("exists")) {
            return ErrorCode.PHONE_EXISTS;
        } else if (lower.contains("not active") || lower.contains("inactive")) {
            return ErrorCode.SHIPPER_INACTIVE;
        } else if (lower.contains("invalid status") || lower.contains("status transition")) {
            return ErrorCode.INVALID_STATUS;
        }

        return ErrorCode.BAD_REQUEST;
    }

    private HttpStatus determineHttpStatus(ErrorCode errorCode) {
        return switch (errorCode) {
            case SHIPPER_NOT_FOUND, SHIPMENT_NOT_FOUND, NOT_FOUND -> HttpStatus.NOT_FOUND;
            case PHONE_EXISTS, CONFLICT -> HttpStatus.CONFLICT;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            default -> HttpStatus.BAD_REQUEST;
        };
    }
}
