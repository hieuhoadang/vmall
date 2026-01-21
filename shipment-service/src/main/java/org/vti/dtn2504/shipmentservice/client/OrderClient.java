package org.vti.dtn2504.shipmentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.shipmentservice.dto.response.OrderDetailResponse;

@FeignClient(name = "mall-service", configuration = FeignClientConfig.class)
public interface OrderClient {
    @GetMapping("/api/v1/orders/internal/{orderId}")
    ApiResponse<OrderDetailResponse> getOrderDetailInternal(@PathVariable("orderId") Long orderId);
}
