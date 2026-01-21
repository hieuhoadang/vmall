package org.vti.dtn2504.shipmentservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.shipmentservice.client.OrderClient;
import org.vti.dtn2504.shipmentservice.client.UserManagerClient;
import org.vti.dtn2504.shipmentservice.dto.CodCollectedEvent;
import org.vti.dtn2504.shipmentservice.dto.ShipmentCreatedEvent;
import org.vti.dtn2504.shipmentservice.dto.request.PickupShipmentRequest;
import org.vti.dtn2504.shipmentservice.dto.request.ShipmentRequest;
import org.vti.dtn2504.shipmentservice.dto.request.UpdateShipmentStatusRequest;
import org.vti.dtn2504.shipmentservice.dto.response.AvailableShipmentResponse;
import org.vti.dtn2504.shipmentservice.dto.response.OrderDetailResponse;
import org.vti.dtn2504.shipmentservice.dto.response.ShipmentDetailResponse;
import org.vti.dtn2504.shipmentservice.dto.response.ShipmentResponse;
import org.vti.dtn2504.shipmentservice.entity.Shipment;
import org.vti.dtn2504.shipmentservice.entity.ShipmentAssignment;
import org.vti.dtn2504.shipmentservice.listener.ShipmentDeliveredEvent;
import org.vti.dtn2504.shipmentservice.repository.ShipmentAssignmentRepository;
import org.vti.dtn2504.shipmentservice.repository.ShipmentRepository;
import org.vti.dtn2504.common.api.response.ShipperResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShipmentService {
    private final ShipmentRepository shipmentRepository;
    private final ShipmentAssignmentRepository shipmentAssignmentRepository;
    private final UserManagerClient userManagerClient;
    private final RabbitTemplate rabbitTemplate;
    private final Environment environment;
    private final OrderClient orderClient;

    /**
     * Tạo shipment từ order
     */
    public ShipmentResponse createShipment(ShipmentRequest request) {
        log.info("Tạo shipment cho order: {}", request.getOrderId());

        // Kiểm tra đã tồn tại shipment chưa
        if (shipmentRepository.existsByOrderId(request.getOrderId())) {
            throw new RuntimeException("Order đã có shipment rồi");
        }

        // Tính phí vận chuyển
        BigDecimal shippingFee = calculateShippingFee(request.getWeightGrams());
        LocalDateTime expectedDelivery = LocalDateTime.now().plusDays(3);

        // Tạo shipment
        Shipment shipment = Shipment.builder()
                .orderId(request.getOrderId())
                .customerName(request.getCustomerName())
                .customerPhone(request.getCustomerPhone())
                .shippingAddress(request.getShippingAddress())
                .codAmount(request.getCodAmount())
                .shippingFee(shippingFee)
                .weightGrams(request.getWeightGrams())
                .status("PENDING")
                .expectedDeliveryAt(expectedDelivery)
                .build();

        shipment = shipmentRepository.save(shipment);
        log.info("Đã tạo shipment: {}", shipment.getTrackingNumber());

        // Gửi event về order-service để update shippingFee
        sendShipmentCreatedEvent(shipment);

        return toShipmentResponse(shipment);
    }

    /**
     * Lấy danh sách shipment chờ shipper nhận (PENDING)
     */
    @Transactional(readOnly = true)
    public List<AvailableShipmentResponse> getAvailableShipments() {
        return shipmentRepository.findByStatus("PENDING").stream()
                .map(this::toAvailableShipmentResponse)
                .collect(Collectors.toList());
    }

    /**
     * Admin assign shipper cho shipment
     */
    public void assignShipperByAdmin(Long shipmentId, Long shipperId) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new RuntimeException("Shipment không tồn tại"));

        if (!"PENDING".equals(shipment.getStatus())) {
            throw new RuntimeException("Chỉ có thể assign shipper cho shipment PENDING");
        }

        if (shipmentAssignmentRepository.existsByShipmentId(shipmentId)) {
            throw new RuntimeException("Shipment đã được assign rồi");
        }

        // Kiểm tra shipper có tồn tại và available không (gọi user-manager)
        validateShipperAvailable(shipperId);

        // Tạo assignment
        ShipmentAssignment assignment = ShipmentAssignment.builder()
                .shipmentId(shipmentId)
                .shipperId(shipperId)
                .assignedBy("ADMIN")
                .assignedAt(LocalDateTime.now())
                .status("ASSIGNED")
                .build();
        shipmentAssignmentRepository.save(assignment);

        // Update shipment status
        shipment.setStatus("ASSIGNED");
        shipment.setAssignedAt(LocalDateTime.now());
        shipmentRepository.save(shipment);

        // Update shipper status sang BUSY (gọi user-manager)
        updateShipperStatusToUserManager(shipperId, "BUSY");

        log.info("Admin assigned shipper {} to shipment {}", shipperId, shipmentId);
    }

    /**
     * Shipper tự nhận đơn
     */
    public void pickupShipment(Long shipperId, PickupShipmentRequest request) {
        Shipment shipment = shipmentRepository.findById(request.getShipmentId())
                .orElseThrow(() -> new RuntimeException("Shipment không tồn tại"));

        if (!"PENDING".equals(shipment.getStatus())) {
            throw new RuntimeException("Shipment không còn available");
        }

        if (shipmentAssignmentRepository.existsByShipmentId(request.getShipmentId())) {
            throw new RuntimeException("Shipment đã được nhận rồi");
        }

        // Kiểm tra shipper có active không (gọi user-manager)
        validateShipperAvailable(shipperId);

        // Tạo assignment
        ShipmentAssignment assignment = ShipmentAssignment.builder()
                .shipmentId(request.getShipmentId())
                .shipperId(shipperId)
                .assignedBy("SELF_PICKUP")
                .assignedAt(LocalDateTime.now())
                .acceptedAt(LocalDateTime.now())
                .status("ACCEPTED")
                .note(request.getNote())
                .build();
        shipmentAssignmentRepository.save(assignment);

        // Update shipment
        shipment.setStatus("ASSIGNED");
        shipment.setAssignedAt(LocalDateTime.now());
        shipmentRepository.save(shipment);

        // Update shipper status sang BUSY
        updateShipperStatusToUserManager(shipperId, "BUSY");

        log.info("Shipper {} picked up shipment {}", shipperId, request.getShipmentId());
    }

    /**
     * Cập nhật trạng thái shipment
     */
    public void updateStatus(Long shipmentId, UpdateShipmentStatusRequest request) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new RuntimeException("Shipment không tồn tại"));

        validateStatusTransition(shipment.getStatus(), request.getStatus());

        String oldStatus = shipment.getStatus();
        shipment.setStatus(request.getStatus());

        LocalDateTime now = LocalDateTime.now();

        switch (request.getStatus().toUpperCase()) {
            case "PICKED_UP":
                shipment.setPickedAt(now);
                updateAssignmentStatus(shipmentId, "PICKED_UP");
                log.info("Shipper đã lấy hàng: shipmentId={}", shipmentId);
                break;

            case "SHIPPING":
                shipment.setShippingAt(now);
                log.info("Đang giao hàng: shipmentId={}", shipmentId);
                break;

            case "DELIVERED":
                shipment.setDeliveredAt(now);
                handleDelivered(shipment);
                log.info("Đã giao hàng thành công: shipmentId={}", shipmentId);
                break;

            case "FAILED":
                shipment.setFailedAt(now);
                shipment.setFailureReason(request.getNote());
                handleFailed(shipmentId);
                log.info("Giao hàng thất bại: shipmentId={}", shipmentId);
                break;
        }

        shipmentRepository.save(shipment);
        log.info("Updated shipment {} status: {} -> {}", shipmentId, oldStatus, request.getStatus());
    }

    /**
     * Lấy shipment theo ID
     */
    @Transactional(readOnly = true)
    public ShipmentDetailResponse getShipmentById(Long shipmentId) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new RuntimeException("Shipment không tồn tại"));

        ShipmentAssignment assignment = shipmentAssignmentRepository.findByShipmentId(shipmentId)
                .orElse(null);

        return toDetailResponse(shipment, assignment);
    }

    /**
     * Lấy shipment theo order ID
     */
    @Transactional(readOnly = true)
    public ShipmentDetailResponse getShipmentByOrderId(Long orderId) {
        Shipment shipment = shipmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy shipment cho order " + orderId));

        ShipmentAssignment assignment = shipmentAssignmentRepository.findByShipmentId(shipment.getId())
                .orElse(null);

        return toDetailResponse(shipment, assignment);
    }

    /**
     * Lấy shipment theo tracking number
     */
    @Transactional(readOnly = true)
    public ShipmentDetailResponse getShipmentByTrackingNumber(String trackingNumber) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy shipment: " + trackingNumber));

        ShipmentAssignment assignment = shipmentAssignmentRepository.findByShipmentId(shipment.getId())
                .orElse(null);

        return toDetailResponse(shipment, assignment);
    }

    /**
     * Lấy danh sách shipment của shipper
     */
    @Transactional(readOnly = true)
    public List<ShipmentDetailResponse> getShipmentsByShipper(Long shipperId) {
        List<ShipmentAssignment> assignments = shipmentAssignmentRepository.findByShipperId(shipperId);

        return assignments.stream()
                .map(assignment -> {
                    Shipment shipment = shipmentRepository.findById(assignment.getShipmentId())
                            .orElse(null);
                    return shipment != null ? toDetailResponse(shipment, assignment) : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Lấy tất cả shipments
     */
    @Transactional(readOnly = true)
    public List<ShipmentDetailResponse> getAllShipments() {
        return shipmentRepository.findAll().stream()
                .map(shipment -> {
                    ShipmentAssignment assignment = shipmentAssignmentRepository
                            .findByShipmentId(shipment.getId())
                            .orElse(null);
                    return toDetailResponse(shipment, assignment);
                })
                .collect(Collectors.toList());
    }

    /**
     * Lấy shipments theo status
     */
    @Transactional(readOnly = true)
    public List<ShipmentDetailResponse> getShipmentsByStatus(String status) {
        return shipmentRepository.findByStatus(status).stream()
                .map(shipment -> {
                    ShipmentAssignment assignment = shipmentAssignmentRepository
                            .findByShipmentId(shipment.getId())
                            .orElse(null);
                    return toDetailResponse(shipment, assignment);
                })
                .collect(Collectors.toList());
    }

    public boolean existsByOrderId(Long orderId) {
        return shipmentRepository.existsByOrderId(orderId);
    }

    public void reportCodCollected(Long shipmentId, Long shipperId){
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(()-> new RuntimeException("Shipment không tồn tại"));

        if(shipment.getCodAmount().compareTo(BigDecimal.ZERO)<=0){
            throw new RuntimeException("Shipment không phải là phương thức COD");
        }

        CodCollectedEvent event = CodCollectedEvent.builder()
                .orderId(shipment.getOrderId())
                .shipmentId(shipperId)
                .codAmount(shipment.getCodAmount())
                .shipperId(shipperId)
                .collectedAt(LocalDateTime.now())
                .build();

        rabbitTemplate.convertAndSend(
                environment.getProperty("queue.cod.exchange"),
                environment.getProperty("queue.cod.routing-key"),
                event
        );

        log.info("Shipper {} reported COD for shipment {}", shipperId, shipmentId);
    }

    /*
    * xử lý giao hàng thành công
    */
    private void handleDelivered(Shipment shipment) {
        updateAssignmentStatus(shipment.getId(), "COMPLETED");

        ShipmentAssignment assignment = shipmentAssignmentRepository.findByShipmentId(shipment.getId())
                .orElseThrow(()-> new RuntimeException("Không tìm thấy chỉ định người vận chuyển"));

        // cập nhật shipper status về ACTIVE
        updateShipperStatusToUserManager(assignment.getShipperId(),"ACTIVE");
        // cập nhật shipper status
        try{
            userManagerClient.updateAfterDeliveryInternal(assignment.getShipperId(), null);
        } catch (Exception e) {
            log.error("Lỗi khi cập nhật sau giao hàng: {}", e.getMessage(), e);
        }
        // Lấy thông tin shipper và customer
        String shipperName = getShipperName(assignment.getShipperId());
        String customerEmail = getCustomerEmail(shipment.getOrderId());
        Long customerId = getCustomerId(shipment.getOrderId());
        // gửi shipment_delivered event
        sendShipmentDeliveredEvent(shipment, assignment.getShipperId(), shipperName, customerEmail, customerId);

    }

    /**
     * Lấy tên shipper từ user-manager
     */
    private String getShipperName(Long shipperId) {
        try {
            ApiResponse<ShipperResponse> response = userManagerClient.getShipperByIdInternal(shipperId);
            if (response.getData() != null) {
                return response.getData().getFullName();
            }
        } catch (Exception e) {
            log.error("Lỗi khi lấy shipper name: {}", e.getMessage());
        }
        return "Shipper";
    }
    /**
     * Lấy email customer từ mall-service
     */
    private String getCustomerEmail(Long orderId) {
        try {
            ApiResponse<OrderDetailResponse> response = orderClient.getOrderDetailInternal(orderId);
            if (response.getData() != null) {
                return response.getData().getUserEmail();
            }
        } catch (Exception e) {
            log.error("Lỗi khi lấy customer email: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Lấy customer ID từ order
     */
    private Long getCustomerId(Long orderId) {
        try {
            ApiResponse<OrderDetailResponse> response = orderClient.getOrderDetailInternal(orderId);
            if (response != null && response.getData() != null) {
                return response.getData().getUserId();
            }
        } catch (Exception e) {
            log.error("Lỗi khi lấy customer ID: {}", e.getMessage(), e);
        }
        return null;
    }
    private void handleFailed(Long shipmentId) {
        updateAssignmentStatus(shipmentId, "FAILED");

        // Trả shipper về ACTIVE
        shipmentAssignmentRepository.findByShipmentId(shipmentId).ifPresent(assignment -> {
            updateShipperStatusToUserManager(assignment.getShipperId(), "ACTIVE");
        });
    }

    private void updateAssignmentStatus(Long shipmentId, String status) {
        shipmentAssignmentRepository.findByShipmentId(shipmentId).ifPresent(assignment -> {
            assignment.setStatus(status);
            shipmentAssignmentRepository.save(assignment);
        });
    }

    private void validateShipperAvailable(Long shipperId) {
        try {
            ApiResponse<ShipperResponse> response = userManagerClient.getMyShipperInfo();
            if (response.getData() == null) {
                throw new RuntimeException("Shipper không tồn tại: " + shipperId);
            }

            ShipperResponse shipper = response.getData();
            if (!"ACTIVE".equals(shipper.getStatus())) {
                throw new RuntimeException("Shipper không available: " + shipper.getStatus());
            }
        } catch (Exception e) {
            log.error("Lỗi khi validate shipper {}: {}", shipperId, e.getMessage());
            throw new RuntimeException("Không thể validate shipper");
        }
    }

    private void updateShipperStatusToUserManager(Long shipperId, String status) {
        try {
            userManagerClient.updateShipperStatusInternal(shipperId, status);
            log.info("Updated shipper {} status to {}", shipperId, status);
        } catch (Exception e) {
            log.error("Lỗi khi update shipper status: {}", e.getMessage());
        }
    }



    /**
     * GỬI SHIPMENT_CREATED event
     */
    private void sendShipmentCreatedEvent(Shipment shipment) {
        ShipmentCreatedEvent event = ShipmentCreatedEvent.builder()
                .shipmentId(shipment.getId())
                .orderId(shipment.getOrderId())
                .trackingNumber(shipment.getTrackingNumber())
                .shippingFee(shipment.getShippingFee())
                .expectedDeliveryAt(shipment.getExpectedDeliveryAt())
                .createdAt(shipment.getCreatedAt())
                .build();

        try {
            String exchange = environment.getProperty("queue.exchange","order.events.exchange");
            String routingKey = environment.getProperty("queue.shipment-created.routing-key","shipment-created");
            rabbitTemplate.convertAndSend(exchange,routingKey,event);
            log.info("Sent SHIPMENT_CREATED event for order {}", shipment.getOrderId());
        } catch (Exception e) {
            log.error("Failed to send ShipmentCreated event: {}", e.getMessage(), e);
        }
    }

    /**
     * GỬI SHIPMENT_DELIVERED event
     */
    private void sendShipmentDeliveredEvent(Shipment shipment, Long shipperId, String shipperName, String customerEmail, Long customerId) {
        ShipmentDeliveredEvent event = ShipmentDeliveredEvent.builder()
                .shipmentId(shipment.getId())
                .orderId(shipment.getOrderId())
                .trackingNumber(shipment.getTrackingNumber())
                .shipmentId(shipperId)
                .shipperName(shipperName)
                .userId(customerId)
                .customerName(shipment.getCustomerName())
                .customerEmail(customerEmail)
                .customerPhone(shipment.getCustomerPhone())
                .codAmount(shipment.getCodAmount())
                .deliveredAt(shipment.getDeliveredAt())
                .build();

        try{
          String exchange = environment.getProperty("queue.exchange","order.events.exchange");
          String routingKey = environment.getProperty("queue.delivery.routing-key","shipment-delivered");
          rabbitTemplate.convertAndSend(exchange,routingKey,event);
            log.info("Đã gửi SHIPMENT_DELIVERED EVENT | orderId={}, shipmentId={}", shipment.getOrderId(), shipment.getId());
        }catch (Exception e){
            log.error("Gửi SHIPMENT_DELIVERED EVENT thất bại: {}", e.getMessage());
        }
    }

    private BigDecimal calculateShippingFee(Integer weightGrams) {
        if (weightGrams == null || weightGrams <= 0) return new BigDecimal("30000");
        double weightKg = weightGrams / 1000.0;
        if (weightKg <= 1) return new BigDecimal("30000");
        else if (weightKg <= 3) return new BigDecimal("50000");
        else if (weightKg <= 5) return new BigDecimal("70000");
        else return new BigDecimal("100000");
    }

    private void validateStatusTransition(String currentStatus, String newStatus) {
        boolean isValid = switch (currentStatus) {
            case "PENDING" -> List.of("ASSIGNED", "FAILED").contains(newStatus);
            case "ASSIGNED" -> List.of("PICKED_UP", "FAILED").contains(newStatus);
            case "PICKED_UP" -> List.of("SHIPPING", "FAILED").contains(newStatus);
            case "SHIPPING" -> List.of("DELIVERED", "FAILED").contains(newStatus);
            default -> false;
        };

        if (!isValid) {
            throw new RuntimeException("Invalid status transition: " + currentStatus + " -> " + newStatus);
        }
    }

    // ==================== RESPONSE MAPPERS ====================

    private ShipmentResponse toShipmentResponse(Shipment shipment) {
        return ShipmentResponse.builder()
                .shipmentId(shipment.getId())
                .orderId(shipment.getOrderId())
                .trackingNumber(shipment.getTrackingNumber())
                .shippingFee(shipment.getShippingFee())
                .expectedDeliveryAt(shipment.getExpectedDeliveryAt())
                .build();
    }

    private AvailableShipmentResponse toAvailableShipmentResponse(Shipment shipment) {
        return AvailableShipmentResponse.builder()
                .shipmentId(shipment.getId())
                .trackingNumber(shipment.getTrackingNumber())
                .orderId(shipment.getOrderId())
                .customerName(shipment.getCustomerName())
                .customerPhone(shipment.getCustomerPhone())
                .shippingAddress(shipment.getShippingAddress())
                .codAmount(shipment.getCodAmount())
                .shippingFee(shipment.getShippingFee())
                .weightGrams(shipment.getWeightGrams())
                .expectedDeliveryAt(shipment.getExpectedDeliveryAt())
                .createdAt(shipment.getCreatedAt())
                .build();
    }

    private ShipmentDetailResponse toDetailResponse(Shipment shipment, ShipmentAssignment assignment) {
        return ShipmentDetailResponse.builder()
                .id(shipment.getId())
                .orderId(shipment.getOrderId())
                .trackingNumber(shipment.getTrackingNumber())
                .customerName(shipment.getCustomerName())
                .customerPhone(shipment.getCustomerPhone())
                .shippingAddress(shipment.getShippingAddress())
                .codAmount(shipment.getCodAmount())
                .shippingFee(shipment.getShippingFee())
                .weightGrams(shipment.getWeightGrams())
                .carrier(shipment.getCarrier())
                .status(shipment.getStatus())
                .assignedShipperId(assignment != null ? assignment.getShipperId() : null)
                .assignedBy(assignment != null ? assignment.getAssignedBy() : null)
                .assignedAt(shipment.getAssignedAt())
                .pickedAt(shipment.getPickedAt())
                .shippingAt(shipment.getShippingAt())
                .expectedDeliveryAt(shipment.getExpectedDeliveryAt())
                .deliveredAt(shipment.getDeliveredAt())
                .failedAt(shipment.getFailedAt())
                .failureReason(shipment.getFailureReason())
                .createdAt(shipment.getCreatedAt())
                .build();
    }
}
