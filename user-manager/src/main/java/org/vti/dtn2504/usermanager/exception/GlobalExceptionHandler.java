package org.vti.dtn2504.usermanager.exception;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.common.api.response.ErrorCode;
import org.vti.dtn2504.common.api.response.ResponseStatus;

import java.time.LocalDateTime;
import java.util.*;


@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // 1. Validation @Valid trong @RequestBody
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidationErrors(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> {
                    Map<String, String> map = new HashMap<>();
                    map.put("field", error.getField());
                    map.put("message", Objects.requireNonNullElse(error.getDefaultMessage(), "Invalid value"));
                    return map;
                })
                .toList();

        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Dữ liệu đầu vào không hợp lệ")
                .errorCode(ErrorCode.VALIDATION_ERROR.getCode())
                .data(errors)
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.badRequest().body(response);
    }

    // 2. Validation @Validated trong @PathVariable / @RequestParam
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<?>> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        List<Map<String, String>> errors = ex.getConstraintViolations().stream()
                .map(violation -> {
                    Map<String, String> map = new HashMap<>();
                    String propertyPath = violation.getPropertyPath().toString();
                    String field = propertyPath.substring(propertyPath.lastIndexOf('.') + 1);
                    map.put("field", field);
                    map.put("message", violation.getMessage());
                    return map;
                })
                .toList();

        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Dữ liệu đầu vào không hợp lệ")
                .errorCode(ErrorCode.VALIDATION_ERROR.getCode())
                .data(errors)
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();

        return ResponseEntity.badRequest().body(response);
    }

    // 3. Sai tài khoản / mật khẩu
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<?>> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Tài khoản hoặc mật khẩu không đúng")
                .errorCode(ErrorCode.INVALID_CREDENTIALS.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    // 4. Tài khoản bị khóa / banned
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<?>> handleAccountDisabled(DisabledException ex, HttpServletRequest request) {
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Tài khoản đã bị khóa hoặc chưa kích hoạt")
                .errorCode(ErrorCode.ACCOUNT_DISABLED.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    // 5. Không có quyền (ROLE sai hoặc @PreAuthorize)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<?>> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Bạn không có quyền thực hiện hành động này")
                .errorCode(ErrorCode.FORBIDDEN.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    // 6. JWT không hợp lệ / hết hạn / sai định dạng
    @ExceptionHandler({org.springframework.security.oauth2.jwt.JwtException.class,
            org.springframework.security.oauth2.server.resource.InvalidBearerTokenException.class,
            ExpiredJwtException.class,
            MalformedJwtException.class,
            JwtException.class})
    public ResponseEntity<ApiResponse<?>> handleJwtException(Exception ex, HttpServletRequest request) {
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Token không hợp lệ hoặc đã hết hạn")
                .errorCode(ErrorCode.TOKEN_INVALID.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    // 7. User đã tồn tại (đăng ký trùng)
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ApiResponse<?>> handleUserExists(UserAlreadyExistsException ex, HttpServletRequest request) {
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message(ex.getMessage())
                .errorCode(ErrorCode.USER_EXISTS.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    // 8. Không tìm thấy resource (user, address, session...)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<?>> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message(ex.getMessage())
                .errorCode(ErrorCode.NOT_FOUND.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    // 9. Business error chung (RuntimeException có message)
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<?>> handleBusinessError(RuntimeException ex, HttpServletRequest request) {
        log.warn("Business error: {}", ex.getMessage());
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message(ex.getMessage())
                .errorCode(ErrorCode.BAD_REQUEST.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.badRequest().body(response);
    }

    // 10. Lỗi hệ thống không mong muốn
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error", ex);
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message("Có lỗi xảy ra, vui lòng thử lại sau")
                .errorCode(ErrorCode.INTERNAL_SERVER_ERROR.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<?>> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        ApiResponse<?> response = ApiResponse.builder()
                .status(ResponseStatus.ERROR)
                .message(ex.getMessage())
                .errorCode(ErrorCode.BAD_REQUEST.getCode())
                .path(request.getRequestURI())
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.badRequest().body(response);
    }
}
