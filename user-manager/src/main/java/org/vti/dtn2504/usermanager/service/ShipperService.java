package org.vti.dtn2504.usermanager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.usermanager.dto.request.CreateShipperRequest;
import org.vti.dtn2504.usermanager.dto.request.UpdateShipperRequest;
import org.vti.dtn2504.usermanager.dto.response.ShipperResponse;
import org.vti.dtn2504.usermanager.entity.Shipper;
import org.vti.dtn2504.usermanager.entity.User;
import org.vti.dtn2504.usermanager.enums.UserRole;
import org.vti.dtn2504.usermanager.enums.UserStatus;
import org.vti.dtn2504.usermanager.repository.ShipperRepository;
import org.vti.dtn2504.usermanager.repository.UserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ShipperService {
    private final ShipperRepository shipperRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    /**
     * Admin tạo tài khoản shipper
     */
    public ShipperResponse createShipper(CreateShipperRequest request) {
        // 1. Kiểm tra username và email đã tồn tại chưa
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username đã tồn tại");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email đã tồn tại");
        }

        // 2. Tạo User với role SHIPPER
        User user = User.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .phone(request.getPhone())
                .fullName(request.getFullName())
                .role(UserRole.SHIPPER)
                .status(UserStatus.ACTIVE)
                .isDeleted(false)
                .build();
        user = userRepository.save(user);

        // 3. Tạo Shipper record
        Shipper shipper = Shipper.builder()
                .userId(user.getId())
                .vehicle(request.getVehicle())
                .status("ACTIVE")
                .totalDelivered(0)
                .rating(BigDecimal.ZERO)
                .build();
        shipper = shipperRepository.save(shipper);

        log.info("Created shipper: {} for user: {}", shipper.getId(), user.getUsername());
        return toResponse(shipper, user);
    }

    /**
     * Lấy thông tin shipper theo userId
     */
    @Transactional(readOnly = true)
    public ShipperResponse getShipperByUserId(Long userId) {
        Shipper shipper = shipperRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Shipper không tồn tại"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        return toResponse(shipper, user);
    }

    /**
     * Lấy thông tin shipper theo shipperId
     */
    @Transactional(readOnly = true)
    public ShipperResponse getShipperById(Long shipperId) {
        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(() -> new RuntimeException("Shipper không tồn tại"));

        User user = userRepository.findById(shipper.getUserId())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        return toResponse(shipper, user);
    }

    /**
     * Lấy danh sách tất cả shipper
     */
    @Transactional(readOnly = true)
    public List<ShipperResponse> getAllShippers() {
        return shipperRepository.findAll().stream()
                .map(shipper -> {
                    User user = userRepository.findById(shipper.getUserId()).orElse(null);
                    return user != null ? toResponse(shipper, user) : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Lấy danh sách shipper đang hoạt động
     */
    @Transactional(readOnly = true)
    public List<ShipperResponse> getActiveShippers() {
        return shipperRepository.findByStatus("ACTIVE").stream()
                .map(shipper -> {
                    User user = userRepository.findById(shipper.getUserId()).orElse(null);
                    return user != null ? toResponse(shipper, user) : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Lấy danh sách shipper sẵn sàng (sắp xếp theo rating và số đơn đã giao)
     */
    @Transactional(readOnly = true)
    public List<ShipperResponse> getAvailableShippers() {
        return shipperRepository.findAvailableShippers().stream()
                .map(shipper -> {
                    User user = userRepository.findById(shipper.getUserId()).orElse(null);
                    return user != null ? toResponse(shipper, user) : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Cập nhật thông tin shipper
     */
    public ShipperResponse updateShipper(Long shipperId, UpdateShipperRequest request) {
        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(() -> new RuntimeException("Shipper không tồn tại"));

        if (request.getVehicle() != null) {
            shipper.setVehicle(request.getVehicle());
        }

        if (request.getStatus() != null) {
            if (!List.of("ACTIVE", "INACTIVE", "BUSY").contains(request.getStatus())) {
                throw new RuntimeException("Status không hợp lệ");
            }
            shipper.setStatus(request.getStatus());
        }

        shipper = shipperRepository.save(shipper);

        User user = userRepository.findById(shipper.getUserId())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        log.info("Updated shipper: {}", shipperId);
        return toResponse(shipper, user);
    }

    /**
     * Cập nhật status shipper
     */
    public void updateShipperStatus(Long shipperId, String status) {
        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(() -> new RuntimeException("Shipper không tồn tại"));

        if (!List.of("ACTIVE", "INACTIVE", "BUSY").contains(status)) {
            throw new RuntimeException("Status không hợp lệ: " + status);
        }

        shipper.setStatus(status);
        shipperRepository.save(shipper);
        log.info("Updated shipper {} status to {}", shipperId, status);
    }

    /**
     * Cập nhật sau khi giao hàng thành công
     */
    public void updateAfterDelivery(Long shipperId, BigDecimal newRating) {
        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(() -> new RuntimeException("Shipper không tồn tại"));

        // Tăng số đơn đã giao
        shipper.setTotalDelivered(shipper.getTotalDelivered() + 1);

        // Cập nhật rating trung bình
        if (newRating != null) {
            BigDecimal currentRating = shipper.getRating();
            int totalDelivered = shipper.getTotalDelivered();

            // Công thức: (currentRating * (n-1) + newRating) / n
            BigDecimal totalRating = currentRating.multiply(new BigDecimal(totalDelivered - 1))
                    .add(newRating);
            BigDecimal avgRating = totalRating.divide(new BigDecimal(totalDelivered), 2, RoundingMode.HALF_UP);

            shipper.setRating(avgRating);
        }

        // Đổi status về ACTIVE nếu đang BUSY
        if ("BUSY".equals(shipper.getStatus())) {
            shipper.setStatus("ACTIVE");
        }

        shipperRepository.save(shipper);
        log.info("Updated shipper {} after delivery: total={}, rating={}",
                shipperId, shipper.getTotalDelivered(), shipper.getRating());
    }

    /**
     * Xóa shipper (soft delete user)
     */
    public void deleteShipper(Long shipperId) {
        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(() -> new RuntimeException("Shipper không tồn tại"));

        User user = userRepository.findById(shipper.getUserId())
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Soft delete user
        user.setDeleted(true);
        user.setDeletedAt(LocalDateTime.now());
        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);

        // Delete shipper record
        shipperRepository.delete(shipper);

        log.info("Deleted shipper: {}", shipperId);
    }

    private ShipperResponse toResponse(Shipper shipper, User user) {
        return ShipperResponse.builder()
                .id(shipper.getId())
                .userId(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .vehicle(shipper.getVehicle())
                .status(shipper.getStatus())
                .totalDelivered(shipper.getTotalDelivered())
                .rating(shipper.getRating())
                .createdAt(shipper.getCreatedAt())
                .build();
    }
}
