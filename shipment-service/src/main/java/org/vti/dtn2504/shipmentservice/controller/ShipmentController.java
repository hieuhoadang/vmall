package org.vti.dtn2504.shipmentservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.common.api.response.ShipperResponse;
import org.vti.dtn2504.shipmentservice.client.UserManagerClient;
import org.vti.dtn2504.shipmentservice.dto.request.PickupShipmentRequest;
import org.vti.dtn2504.shipmentservice.dto.request.UpdateShipmentStatusRequest;
import org.vti.dtn2504.shipmentservice.dto.response.AvailableShipmentResponse;
import org.vti.dtn2504.shipmentservice.dto.response.ShipmentDetailResponse;
import org.vti.dtn2504.shipmentservice.dto.response.UserResponse;
import org.vti.dtn2504.shipmentservice.service.ShipmentService;


import java.util.List;

@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
public class ShipmentController {
    private final ShipmentService shipmentService;
    private final UserManagerClient userManagerClient;


    @PreAuthorize("hasRole('SHIPPER')")
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<AvailableShipmentResponse>>> getAvailableShipments() {
        List<AvailableShipmentResponse> shipments = shipmentService.getAvailableShipments();
        return ResponseEntity.ok(ApiResponse.success(shipments, "Lấy danh sách shipment available"));
    }

    /**
     * Shipper tự nhận đơn
     */
    @PreAuthorize("hasRole('SHIPPER')")
    @PostMapping("/pickup")
    public ResponseEntity<ApiResponse<Void>> pickupShipment(
            @Valid @RequestBody PickupShipmentRequest request) {
        Long shipperId = getCurrentShipperId();
        shipmentService.pickupShipment(shipperId, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Nhận đơn thành công"));
    }

    /**
     * Lấy danh sách shipment của shipper hiện tại
     */
    @PreAuthorize("hasRole('SHIPPER')")
    @GetMapping("/my-shipments")
    public ResponseEntity<ApiResponse<List<ShipmentDetailResponse>>> getMyShipments() {
        Long shipperId = getCurrentShipperId();
        List<ShipmentDetailResponse> shipments = shipmentService.getShipmentsByShipper(shipperId);
        return ResponseEntity.ok(ApiResponse.success(shipments, "Lấy danh sách shipment của tôi"));
    }

    /**
     * Shipper cập nhật trạng thái shipment
     * Status: PICKED_UP, SHIPPING, DELIVERED, FAILED
     */
    @PreAuthorize("hasRole('SHIPPER')")
    @PutMapping("/{shipmentId}/status")
    public ResponseEntity<ApiResponse<Void>> updateShipmentStatus(
            @PathVariable Long shipmentId,
            @Valid @RequestBody UpdateShipmentStatusRequest request) {
        shipmentService.updateStatus(shipmentId, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Cập nhật trạng thái thành công"));
    }

    /**
     * Shipper báo cáo đã thu tiền COD
     */
    @PreAuthorize("hasRole('SHIPPER')")
    @PostMapping("/{shipmentId}/report-cod")
    public ResponseEntity<ApiResponse<Void>> reportCodCollected(
            @PathVariable Long shipmentId
    ) {
        Long shipperId = getCurrentShipperId();
        shipmentService.reportCodCollected(shipmentId, shipperId);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Đã báo cáo thu tiền COD, chờ admin duyệt")
        );
    }

    // ==================== ADMIN APIs ====================
    /**
     * Admin assign shipper cho shipment
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{shipmentId}/assign")
    public ResponseEntity<ApiResponse<Void>> assignShipper(
            @PathVariable Long shipmentId,
            @RequestParam Long shipperId) {
        shipmentService.assignShipperByAdmin(shipmentId, shipperId);
        return ResponseEntity.ok(ApiResponse.success(null, "Assign shipper thành công"));
    }
    /**
     * Lấy tất cả shipments
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ShipmentDetailResponse>>> getAllShipments() {
        List<ShipmentDetailResponse> shipments = shipmentService.getAllShipments();
        return ResponseEntity.ok(ApiResponse.success(shipments, "Lấy tất cả shipments"));
    }
    /**
     * Lấy shipments theo status
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<List<ShipmentDetailResponse>>> getShipmentsByStatus(
            @PathVariable String status) {
        List<ShipmentDetailResponse> shipments = shipmentService.getShipmentsByStatus(status);
        return ResponseEntity.ok(ApiResponse.success(shipments, "Lấy shipments theo status"));
    }
    /**
     * Lấy shipment theo ID
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{shipmentId}")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> getShipmentById(
            @PathVariable Long shipmentId) {
        ShipmentDetailResponse shipment = shipmentService.getShipmentById(shipmentId);
        return ResponseEntity.ok(ApiResponse.success(shipment, "Lấy thông tin shipment"));
    }
    /**
     * Lấy shipment theo order ID
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/order/{orderId}")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> getShipmentByOrderId(
            @PathVariable Long orderId) {
        ShipmentDetailResponse shipment = shipmentService.getShipmentByOrderId(orderId);
        return ResponseEntity.ok(ApiResponse.success(shipment, "Lấy shipment theo order"));
    }

    /**
     * Lấy shipment theo tracking number
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/tracking/{trackingNumber}")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> getShipmentByTrackingNumber(
            @PathVariable String trackingNumber) {
        ShipmentDetailResponse shipment = shipmentService.getShipmentByTrackingNumber(trackingNumber);
        return ResponseEntity.ok(ApiResponse.success(shipment, "Lấy shipment theo tracking number"));
    }

    /**
     * Admin cập nhật trạng thái shipment (nếu can thiệp)
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/admin/{shipmentId}/status")
    public ResponseEntity<ApiResponse<Void>> adminUpdateShipmentStatus(
            @PathVariable Long shipmentId,
            @Valid @RequestBody UpdateShipmentStatusRequest request) {
        shipmentService.updateStatus(shipmentId, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Admin cập nhật trạng thái thành công"));
    }

    /**
     * Tracking public
     * User có thể tra cứu đơn hàng bằng tracking number
     */
    @GetMapping("/public/tracking/{trackingNumber}")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> trackShipment(
            @PathVariable String trackingNumber) {
        ShipmentDetailResponse shipment = shipmentService.getShipmentByTrackingNumber(trackingNumber);
        return ResponseEntity.ok(ApiResponse.success(shipment, "Tra cứu vận đơn thành công"));
    }

    // ==================== HELPER METHODS ====================

    private Long getCurrentShipperId() {
        try {
            ApiResponse<UserResponse> userResponse = userManagerClient.getCurrentUser();
            if(userResponse.getData() == null) {
                throw new RuntimeException("Không thể lấy thông tin người dùng");
            }
            userResponse.getData().getId();
            ApiResponse<ShipperResponse> shipperResponse = userManagerClient.getMyShipperInfo();
            if(shipperResponse.getData() == null) {
                throw new RuntimeException("Bạn không phải là shipper");
            }

            Long shipperId = shipperResponse.getData().getId();
            return shipperId;
        }catch (Exception e) {
            throw new RuntimeException("Không thể lấy thông tin shipper" + e.getMessage());
        }
    }
}
