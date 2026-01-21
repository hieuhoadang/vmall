package org.vti.dtn2504.mallservice.exception;

import feign.FeignException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.common.api.response.ErrorCode;
import org.vti.dtn2504.common.api.response.FieldErrorDto;

import java.util.List;


@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<?>> handleRuntimeException(
            RuntimeException ex,
            HttpServletRequest request
    ) {
        log.error("Runtime exception: {}", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(ApiResponse.error(
                        ex.getMessage(),
                        ErrorCode.BAD_REQUEST,
                        request.getRequestURI()
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        List<FieldErrorDto> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> new FieldErrorDto(err.getField(), err.getDefaultMessage()))
                .toList();

        log.error("Validation errors: {}", errors);

        return ResponseEntity.badRequest()
                .body(ApiResponse.validationError(errors));
    }

    ErrorCode errorCode;
    String message;
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ApiResponse<?>> handleFeignException(
            FeignException ex,
            HttpServletRequest request
    ) {
        log.error("Feign exception: status={}, message={}", ex.status(), ex.getMessage());

        errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
        message = "Lỗi khi gọi service khác";

        switch (ex.status()) {
            case 400 -> {
                message = "Bad request tới service khác";
                errorCode = ErrorCode.BAD_REQUEST;
            }
            case 401, 403 -> {
                message = "Unauthorized hoặc không có quyền truy cập";
                errorCode = ErrorCode.UNAUTHORIZED;
            }
            case 404 -> {
                message = "Service không tìm thấy";
                errorCode = ErrorCode.NOT_FOUND;
            }
            default -> {
                if (ex.status() >= 500) {
                    message = "Service đang gặp sự cố";
                    errorCode = ErrorCode.INTERNAL_SERVER_ERROR;
                }
            }
        }

        return ResponseEntity.status(ex.status())
                .body(ApiResponse.error(
                        message,
                        errorCode,
                        request.getRequestURI()
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleGeneralException(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Unexpected exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(
                        "Đã xảy ra lỗi hệ thống",
                        ErrorCode.INTERNAL_SERVER_ERROR,
                        request.getRequestURI()
                ));
    }
}
