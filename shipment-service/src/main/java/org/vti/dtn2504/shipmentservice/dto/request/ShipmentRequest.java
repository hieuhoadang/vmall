package org.vti.dtn2504.shipmentservice.dto.request;

import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentRequest {
    private Long orderId;
    private String customerName;
    private String customerPhone;
    private String shippingAddress;
    private BigDecimal codAmount;
    private Integer weightGrams;
}
