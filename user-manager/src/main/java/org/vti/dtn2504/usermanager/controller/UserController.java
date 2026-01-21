package org.vti.dtn2504.usermanager.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.usermanager.dto.request.*;
import org.vti.dtn2504.usermanager.dto.response.UserAddressResponse;
import org.vti.dtn2504.usermanager.dto.response.UserProfileResponse;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.entity.UserAddress;
import org.vti.dtn2504.usermanager.service.CurrentUserService;
import org.vti.dtn2504.usermanager.service.UserService;

import java.util.List;


@RestController
@RequestMapping(value = "/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CurrentUserService currentUserService;

    /**
    * API cho các service khác gọi lấy current user
    * */
    @GetMapping("/current")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getCurrentUser(){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = currentUserService.getCurrentUserId(auth);
        UserProfileResponse userProfileResponse = userService.getProfile(userId);
        return ResponseEntity.ok(ApiResponse.success(userProfileResponse, "Lấy thông tin người dùng thành công"));
    }

    // Profile
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile (Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        UserProfileResponse profile = userService.getProfile(userId);
        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<String>> updateProfile (@Valid @RequestBody UpdateProfileRequest request, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        userService.updateProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật thành công"));
    }
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<String>> changePassword (@Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        userService.changePassword(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Đổi mật khẩu thành công"));
    }

    // forgot password
    @PostMapping("/forgot-password")
    @SecurityRequirements
    public ResponseEntity<ApiResponse<String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        String otp = userService.sendForgotPasswordOtp(request.getPhone());

        return ResponseEntity.ok(ApiResponse.success("OTP: " + otp));
    }
    // verify otp
    @PostMapping("/forgot-password/verify")
    public ResponseEntity<ApiResponse<String>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        userService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.success("Đổi mật khẩu thành công"));
    }
    //Addresses
    @GetMapping("/addresses")
    public ResponseEntity<ApiResponse<List<UserAddress>>> getAddresses (Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        List<UserAddress> addresses = userService.getProfile(userId).getAddresses();
        return ResponseEntity.ok(ApiResponse.success(addresses));
    }
    @PostMapping("/addresses")
    public ResponseEntity<ApiResponse<UserAddress>> addAddress (@Valid @RequestBody AddAddressRequest request, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        UserAddress address = userService.addAddress(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(address, "Thêm địa chỉ thành công"));
    }
    @PutMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponse<UserAddressResponse>> updateAddress (@PathVariable Long addressId, @Valid @RequestBody UpdateAddressRequest request, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        UserAddressResponse address = userService.updateAddress(userId, addressId, request);
        return ResponseEntity.ok(ApiResponse.success(address, "Cập nhật địa chỉ thành công"));
    }
    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<ApiResponse<String>> deleteAddress (@PathVariable Long addressId, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        userService.deleteAddress(userId, addressId);
        return ResponseEntity.ok(ApiResponse.success("","Xóa địa chỉ thành công"));
    }
    // ADMIN
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<Page<User>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<User> users = userService.getAllUsers(pageable, search);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<User>> getUserById(@PathVariable Long userId) {
        User user = userService.getUserById(userId);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/ban")
    public ResponseEntity<ApiResponse<String>> banUser(@PathVariable Long userId) {
        userService.banUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Đã khóa tài khoản"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/unban")
    public ResponseEntity<ApiResponse<String>> unbanUser(@PathVariable Long userId) {
        userService.unbanUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Đã mở khóa tài khoản"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{userId}")
    public ResponseEntity<ApiResponse<String>> deleteUser(@PathVariable Long userId) {
        userService.softDeleteUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa tài khoản"));
    }
}
