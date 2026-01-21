package org.vti.dtn2504.usermanager.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.usermanager.dto.request.*;
import org.vti.dtn2504.usermanager.dto.response.UserAddressResponse;
import org.vti.dtn2504.usermanager.dto.response.UserProfileResponse;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.entity.UserAddress;
import org.vti.dtn2504.usermanager.enums.UserStatus;
import org.vti.dtn2504.usermanager.exception.ResourceNotFoundException;
import org.vti.dtn2504.usermanager.repository.UserAddressRepository;
import org.vti.dtn2504.usermanager.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Transactional
public class UserService {
    private final UserRepository userRepository;
    private final UserAddressRepository userAddressRepository;
    private final PasswordEncoder passwordEncoder;

    private final Map<String, String> otpStorage = new ConcurrentHashMap<>();

    public String sendForgotPasswordOtp(String phone){
        userRepository.findByPhone(phone).orElseThrow(()-> new RuntimeException("Số điện thoại không tồn tại"));
        String otp = gerenateOtp();
        otpStorage.put(phone,otp);
        System.out.println("OTP cho số điện thoại " + phone + " là: " + otp);
        return otp;
    }
    // verify otp
    public void verifyOtp(VerifyOtpRequest request) {
        String storedOtp = otpStorage.get(request.getPhone());
        if(storedOtp == null){
            throw new RuntimeException("OTP chưa được gửi hoặc đã hết hạn");
        }
        if(!storedOtp.equals(request.getOtp())){
            throw new RuntimeException("OTP không hợp lệ");
        }
        User user = userRepository.findByPhone(request.getPhone()).orElseThrow(()-> new RuntimeException("Không tìm thấy số điện thoại này"));
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        otpStorage.remove(request.getPhone());
    }
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(()-> new RuntimeException("Không tìm thấy user"));
        List<UserAddress> addresses = userAddressRepository.findByUserIdOrderByIsDefaultDesc(userId);
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPhone(),
                user.getFullName(),
                user.getRole().name(),
                user.getStatus().name(),
                addresses
        );
    }

    @Transactional
    public void updateProfile(Long userId, UpdateProfileRequest request){
        User user = userRepository.findById(userId)
                .orElseThrow();
        user.setFullName(request.getFullName());
        user.setPhone(request.getPhone());
        userRepository.save(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request){
        User user = userRepository.findById(userId)
                .orElseThrow();
        if(!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash()))
        {
            throw new RuntimeException("Mật khẩu cũ không đúng");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }
    // User Address
    @Transactional
    public UserAddress addAddress(Long userId, AddAddressRequest request){
        User user = userRepository.findById(userId)
                .orElseThrow();
        if(request.isDefault()){
            userAddressRepository.findByUserId(userId).forEach(a -> a.setDefault(false));
            userAddressRepository.saveAll(userAddressRepository.findByUserId(userId));
        }

        UserAddress userAddress = UserAddress.builder()
                .user(user)
                .receiverName(request.getReceiverName())
                .phone(request.getPhone())
                .addressLine(request.getAddressLine())
                .isDefault(request.isDefault())
                .build();

        return userAddressRepository.save(userAddress);
    }

    @Transactional
    public UserAddressResponse updateAddress(Long userId, Long addressId, UpdateAddressRequest request) {
        UserAddress address = userAddressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ không tồn tại hoặc không thuộc về bạn"));

        if (request.isDefault()) {
            userAddressRepository.findByUserId(userId).forEach(a -> a.setDefault(false));
        }

        if (request.getReceiverName() != null) address.setReceiverName(request.getReceiverName());
        if (request.getPhone() != null) address.setPhone(request.getPhone());
        if (request.getAddressLine() != null) address.setAddressLine(request.getAddressLine());
        address.setDefault(request.isDefault());
        UserAddress updatedAddress = userAddressRepository.save(address);
        return mapperToUserAddressResponse(updatedAddress);
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        UserAddress address = userAddressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Địa chỉ không tồn tại hoặc không thuộc về bạn"));

        userAddressRepository.delete(address);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Page<User> getAllUsers(Pageable pageable, String search) {
        if(search != null && !search.isBlank()) {
            return userRepository.findByFullNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(search, search, pageable);
        }
        return userRepository.findAll(pageable);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với ID: " + userId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void banUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(()-> new ResourceNotFoundException("Không tìm thấy người dùng"));
        if("ADMIN".equals(user.getRole())){
            throw new RuntimeException("Không thể khóa tài khoản quản trị viên");
        }
        user.setStatus(UserStatus.BANNED);
        userRepository.save(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void unbanUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void softDeleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        if ("ADMIN".equals(user.getRole())) {
            throw new RuntimeException("Không thể xóa tài khoản ADMIN");
        }

        user.setDeleted(true);
        user.setDeletedAt(LocalDateTime.now());
        userRepository.save(user);
    }

    private UserAddressResponse mapperToUserAddressResponse(UserAddress userAddress){
        return UserAddressResponse.builder()
                .id(userAddress.getId())
                .receiverName(userAddress.getReceiverName())
                .phone(userAddress.getPhone())
                .addressLine(userAddress.getAddressLine())
                .isDefault(userAddress.isDefault())
                .createdAt(userAddress.getCreatedAt())
                .userId(userAddress.getUser().getId())
                .build();
    }

    private String gerenateOtp()
    {
        return String.valueOf((int)(Math.random()*90000+10000));
    }
}
