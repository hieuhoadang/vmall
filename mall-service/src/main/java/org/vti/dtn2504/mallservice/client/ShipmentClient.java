package org.vti.dtn2504.mallservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.mallservice.dto.request.ShipmentRequest;
import org.vti.dtn2504.mallservice.dto.response.ShipmentResponse;

@FeignClient(name = "shipment-service"
)
public interface ShipmentClient {
    @PostMapping("/api/v1/shipments/create")
    ShipmentResponse createShipment(@RequestBody ShipmentRequest shipmentRequest);

    @PutMapping("/api/v1/shipments/{shipmentId}/order")
    void updateOrderId(@PathVariable Long shipmentId, @RequestParam Long orderId);
}
