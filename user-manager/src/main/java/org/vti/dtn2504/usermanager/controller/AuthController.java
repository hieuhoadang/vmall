package org.vti.dtn2504.usermanager.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.usermanager.dto.UserSessionDTO;
import org.vti.dtn2504.usermanager.dto.request.*;
import org.vti.dtn2504.usermanager.dto.response.LoginResponse;
import org.vti.dtn2504.usermanager.dto.response.RegisterResponse;
import org.vti.dtn2504.usermanager.entity.UserSession;
import org.vti.dtn2504.usermanager.service.AuthService;
import org.vti.dtn2504.usermanager.service.CurrentUserService;
import org.vti.dtn2504.usermanager.service.LogoutService;


import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {
    private final AuthService authService;
    private final LogoutService logoutService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register (@Valid @RequestBody RegisterAdminRequest request) {
        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response,"Đăng ký thành công"));
    }
    @PostMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RegisterResponse>> createUserByAdmin (@Valid @RequestBody CreateUserByAdminRequest request, @AuthenticationPrincipal Jwt jwt) {
        Long adminId = jwt.getClaim("userId");
        RegisterResponse response = authService.createUserByAdmin(request,adminId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout(
            @RequestBody(required = false) LogoutRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            HttpServletRequest httpServletRequest,
            HttpServletResponse httpServletResponse,
            Authentication authentication
    ) {
        logoutService.completeLogout(request, authorization, httpServletRequest, httpServletResponse, authentication);
        return ResponseEntity.ok(ApiResponse.success("Logout thành công"));
    }

}
