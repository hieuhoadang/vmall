package org.vti.dtn2504.shipmentservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShipmentResponse {
    private Long shipmentId;
    private Long orderId;
    private String trackingNumber;
    private BigDecimal shippingFee;
    private LocalDateTime expectedDeliveryAt;

}
