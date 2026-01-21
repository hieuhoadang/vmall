package org.vti.dtn2504.usermanager.controller;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.usermanager.dto.request.CreateShipperRequest;
import org.vti.dtn2504.usermanager.dto.request.DeliveryUpdateRequest;
import org.vti.dtn2504.usermanager.dto.request.UpdateShipperRequest;
import org.vti.dtn2504.usermanager.dto.response.ShipperResponse;
import org.vti.dtn2504.usermanager.service.CurrentUserService;
import org.vti.dtn2504.usermanager.service.ShipperService;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/shippers")
@RequiredArgsConstructor
public class ShipperController {
    private final ShipperService shipperService;
    private final CurrentUserService currentUserService;


    // ADMIN APIs
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<ShipperResponse>> createShipper(
            @Valid @RequestBody CreateShipperRequest request) {
        ShipperResponse shipper = shipperService.createShipper(request);
        return ResponseEntity.ok(ApiResponse.success(shipper, "Tạo shipper thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ShipperResponse>>> getAllShippers() {
        List<ShipperResponse> shippers = shipperService.getAllShippers();
        return ResponseEntity.ok(ApiResponse.success(shippers, "Lấy danh sách shipper thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<ShipperResponse>>> getActiveShippers() {
        List<ShipperResponse> shippers = shipperService.getActiveShippers();
        return ResponseEntity.ok(ApiResponse.success(shippers, "Lấy danh sách shipper đang hoạt động"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<ShipperResponse>>> getAvailableShippers() {
        List<ShipperResponse> shippers = shipperService.getAvailableShippers();
        return ResponseEntity.ok(ApiResponse.success(shippers, "Lấy danh sách shipper sẵn sàng"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{shipperId}")
    public ResponseEntity<ApiResponse<ShipperResponse>> getShipperById(@PathVariable Long shipperId) {
        ShipperResponse shipper = shipperService.getShipperById(shipperId);
        return ResponseEntity.ok(ApiResponse.success(shipper, "Lấy thông tin shipper thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{shipperId}")
    public ResponseEntity<ApiResponse<ShipperResponse>> updateShipper(
            @PathVariable Long shipperId,
            @Valid @RequestBody UpdateShipperRequest request) {
        ShipperResponse shipper = shipperService.updateShipper(shipperId, request);
        return ResponseEntity.ok(ApiResponse.success(shipper, "Cập nhật shipper thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{shipperId}/status")
    public ResponseEntity<ApiResponse<Void>> updateShipperStatus(
            @PathVariable Long shipperId,
            @RequestParam String status) {
        shipperService.updateShipperStatus(shipperId, status);
        return ResponseEntity.ok(ApiResponse.success(null, "Cập nhật trạng thái thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{shipperId}")
    public ResponseEntity<ApiResponse<Void>> deleteShipper(@PathVariable Long shipperId) {
        shipperService.deleteShipper(shipperId);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa shipper thành công"));
    }

    // SHIPPER APIs - Shipper tự xem thông tin của mình
    /**
     * Cũng là API cho shipment-service gọi lấy shipper
     * */

    @PreAuthorize("hasRole('SHIPPER')")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<ShipperResponse>> getMyShipperInfo(Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        ShipperResponse shipper = shipperService.getShipperByUserId(userId);
        return ResponseEntity.ok(ApiResponse.success(shipper, "Lấy thông tin thành công"));
    }

    // ==================== INTERNAL APIs (for Feign Client) ====================
    // Các API này không có authorization, chỉ dùng cho service-to-service communication

    @Hidden
    @GetMapping("/internal/{shipperId}")
    public ResponseEntity<ApiResponse<ShipperResponse>> getShipperByIdInternal(@PathVariable Long shipperId) {
        ShipperResponse shipper = shipperService.getShipperById(shipperId);
        return ResponseEntity.ok(ApiResponse.success(shipper, "Lấy thông tin shipper thành công"));
    }

    @Hidden
    @PutMapping("/internal/{shipperId}/status")
    public ResponseEntity<ApiResponse<Void>> updateShipperStatusInternal(
            @PathVariable Long shipperId,
            @RequestParam String status) {
        shipperService.updateShipperStatus(shipperId, status);
        return ResponseEntity.ok(ApiResponse.success(null, "Cập nhật trạng thái thành công"));
    }

    @Hidden
    @PostMapping("/internal/{shipperId}/delivery")
    public ResponseEntity<ApiResponse<Void>> updateAfterDeliveryInternal(
            @PathVariable Long shipperId,
            @RequestParam(required = false) BigDecimal rating) {
        shipperService.updateAfterDelivery(shipperId, rating);
        return ResponseEntity.ok(ApiResponse.success(null, "Cập nhật sau giao hàng thành công"));
    }

}
