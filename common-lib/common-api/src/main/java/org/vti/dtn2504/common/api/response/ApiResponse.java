package org.vti.dtn2504.common.api.response;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor
public class ApiResponse<T> {
    private ResponseStatus status;
    private T data;
    private String message;
    private String errorCode;
    private LocalDateTime timestamp = LocalDateTime.now();
    private String path;                 // URL gây lỗi

    // SUCCESS
    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .status(ResponseStatus.SUCCESS)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .status(ResponseStatus.SUCCESS)
                .data(data)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    // ERROR cơ bản
    public static <T> ApiResponse<T> error(String message, ErrorCode errorCode) {
        return ApiResponse.<T>builder()
                .status(ResponseStatus.ERROR)
                .message(message)
                .errorCode(errorCode.getCode())
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> error(String message, ErrorCode errorCode, String path) {
        return ApiResponse.<T>builder()
                .status(ResponseStatus.ERROR)
                .message(message)
                .errorCode(errorCode.getCode())
                .path(path)
                .timestamp(LocalDateTime.now())
                .build();
    }

    // Các lỗi phổ biến (rút gọn)
    public static ApiResponse<?> badRequest(String message) {
        return error(message, ErrorCode.BAD_REQUEST);
    }

    public static ApiResponse<?> unauthorized(String message) {
        return error(message, ErrorCode.UNAUTHORIZED);
    }

    public static ApiResponse<?> notFound(String message) {
        return error(message, ErrorCode.NOT_FOUND);
    }

    public static ApiResponse<?> conflict(String message) {
        return error(message, ErrorCode.CONFLICT);
    }

    public static ApiResponse<?> internalError(String message) {
        return error(message, ErrorCode.INTERNAL_SERVER_ERROR);
    }

    // Validation error (FieldError list)
    public static ApiResponse<?> validationError(List<FieldErrorDto> errors) {
        return ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Validation failed")
                .errorCode(ErrorCode.VALIDATION_ERROR.getCode())
                .data(errors)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
