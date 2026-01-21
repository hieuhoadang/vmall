package org.vti.dtn2504.usermanager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.usermanager.dto.request.CreateUserByAdminRequest;
import org.vti.dtn2504.usermanager.dto.request.RegisterAdminRequest;
import org.vti.dtn2504.usermanager.dto.response.RegisterResponse;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.enums.UserRole;
import org.vti.dtn2504.usermanager.enums.UserStatus;
import org.vti.dtn2504.usermanager.exception.UserAlreadyExistsException;
import org.vti.dtn2504.usermanager.repository.UserRepository;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public RegisterResponse register(RegisterAdminRequest request) {
        log.info("Register request: {}", request);
        if(userRepository.existsByUsernameOrEmailOrPhone(request.getUsername(), request.getEmail(), request.getPhone())) {
            throw new UserAlreadyExistsException("Tên người dùng hoặc email hoặc số điện thoại đã được sử dụng");
        }
        User user = User.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .phone(request.getPhone())
                .fullName(request.getFullName())
                .role(UserRole.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(user);

        return new RegisterResponse(user.getId(),user.getUsername());
    }

    @Transactional
    public RegisterResponse createUserByAdmin(CreateUserByAdminRequest request, Long adminId) {
        UserRole userRole = UserRole.from(request.getRole());
        UserStatus userStatus = UserStatus.from(request.getStatus());
        User user = User.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .phone(request.getPhone())
                .fullName(request.getFullName())
                .role(userRole)
                .status(userStatus)
                .createdBy(adminId)
                .updatedBy(adminId)
                .build();

        userRepository.save(user);

        return new RegisterResponse(user.getId(), user.getUsername());
    }

}
