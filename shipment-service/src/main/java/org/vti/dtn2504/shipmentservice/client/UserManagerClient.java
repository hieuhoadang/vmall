package org.vti.dtn2504.shipmentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.common.api.response.ShipperResponse;
import org.vti.dtn2504.shipmentservice.dto.response.UserResponse;

import java.math.BigDecimal;

@FeignClient(name = "user-manager", configuration = FeignClientConfig.class)
public interface UserManagerClient {
    // Lấy current user
    @GetMapping("/api/v1/users/current")
    ApiResponse<UserResponse> getCurrentUser();
    // Lấy current shipper info
    @GetMapping("/api/v1/shippers/me")
    ApiResponse<ShipperResponse> getMyShipperInfo();

    // lấy shipperId
    @GetMapping("/api/v1/shippers/internal/{shipperId}")
    ApiResponse<ShipperResponse> getShipperByIdInternal(@PathVariable("shipperId") Long shipperId);


    @PutMapping("/api/v1/shippers/internal/{shipperId}/status")
    ApiResponse<Void> updateShipperStatusInternal(
            @PathVariable("shipperId") Long shipperId,
            @RequestParam("status") String status);

    @PostMapping("/api/v1/shippers/internal/{shipperId}/delivery")
    ApiResponse<Void> updateAfterDeliveryInternal(
            @PathVariable("shipperId") Long shipperId,
            @RequestParam(value = "rating",required = false) BigDecimal rating);
}
