package org.vti.dtn2504.shipmentservice.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvailableShipmentResponse {
    private Long shipmentId;
    private String trackingNumber;
    private Long orderId;
    private String customerName;
    private String customerPhone;
    private String shippingAddress;
    private BigDecimal codAmount;
    private BigDecimal shippingFee;
    private Integer weightGrams;
    private LocalDateTime expectedDeliveryAt;
    private LocalDateTime createdAt;
}
