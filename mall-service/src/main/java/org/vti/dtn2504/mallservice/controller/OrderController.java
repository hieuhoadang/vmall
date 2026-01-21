package org.vti.dtn2504.mallservice.controller;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.dto.request.CancelOrderRequest;
import org.vti.dtn2504.mallservice.dto.request.PlaceOrderRequest;
import org.vti.dtn2504.mallservice.dto.response.OrderDetailResponse;
import org.vti.dtn2504.mallservice.dto.response.OrderResponse;
import org.vti.dtn2504.mallservice.service.OrderService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(
            @Valid @RequestBody PlaceOrderRequest request,
            Authentication authentication
        ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("Unauthorized");
        }
        OrderResponse response = orderService.placedOrder(request);
        return ResponseEntity.ok(ApiResponse.success(response,"Đặt hàng thành công"));
    }

    @GetMapping("/my-orders")
    public ResponseEntity<ApiResponse<Page<OrderResponse>>> getMyOrders(@RequestParam(defaultValue = "0") int page,
                                                                        @RequestParam(defaultValue = "10") int size)
    {
        Pageable pageable = PageRequest.of(page, size);
        Page<OrderResponse> orders = orderService.getMyOrders(pageable);
        return ResponseEntity.ok(ApiResponse.success(orders,"Lấy danh sách đơn hàng thành công"));
    }

    @GetMapping("my-orders/status/{status}")
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getMyOrdersByStatus(@PathVariable String status)
    {
        List<OrderResponse> orders = orderService.getMyOrdersByStatus(status);
        return ResponseEntity.ok(ApiResponse.success(orders, "Lấy danh sách đơn hàng theo trạng thái thành công"));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrderDetail(@PathVariable Long orderId){
        OrderDetailResponse orderDetail = orderService.getOrderDetail(orderId);
        return ResponseEntity.ok(ApiResponse.success(orderDetail, "Lấy chi tiết đơn hàng thành công"));
    }

    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<ApiResponse<Void>> cancelOrder(@PathVariable Long orderId, @Valid @RequestBody CancelOrderRequest request) {
        orderService.cancelOrder(orderId, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Huỷ đơn hàng thành công"));
    }
    /*
     ===========================================================================================================
     ========================================= ADMIN ===========================================================
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/all")
    public ResponseEntity<ApiResponse<Page<OrderDetailResponse>>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<OrderDetailResponse> orders = orderService.getAllOrders(pageable);
        return ResponseEntity.ok(ApiResponse.success(orders, "Lấy danh sách đơn hàng thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/{orderId}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrderDetailForAdmin(
            @PathVariable Long orderId
    ) {
        OrderDetailResponse order = orderService.getOrderDetailForAdmin(orderId);
        return ResponseEntity.ok(ApiResponse.success(order, "Lấy chi tiết đơn hàng thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/{orderId}/status")
    public ResponseEntity<ApiResponse<Void>> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam String status,
            @RequestParam(required = false) String note
    ) {
        orderService.updateOrderStatus(orderId, status, note);
        return ResponseEntity.ok(ApiResponse.success(null, "Cập nhật trạng thái thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/{orderId}/confirm-payment")
    public ResponseEntity<ApiResponse<Void>> confirmPayment(@PathVariable Long orderId) {
        orderService.confirmPayment(orderId);
        return ResponseEntity.ok(ApiResponse.success(null, "Xác nhận thanh toán thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/{orderId}/approve-cod")
    public ResponseEntity<ApiResponse<Void>> approveCodPayment(
            @PathVariable Long orderId
    ) {
        orderService.approveCodPayment(orderId);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Đã duyệt thanh toán COD")
        );
    }

    // FEIGNCLIENT =============================================
    @Hidden // Ẩn khỏi Swagger UI
    @GetMapping("/internal/{orderId}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrderDetailInternal(@PathVariable Long orderId) {
        OrderDetailResponse orderDetail = orderService.getOrderDetailForAdmin(orderId);
        return ResponseEntity.ok(ApiResponse.success(orderDetail, "Lấy chi tiết đơn hàng thành công"));
    }
}
