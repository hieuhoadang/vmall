package org.vti.dtn2504.mallservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentResponse {
    private Long shipmentId;
    private String trackingNumber;
    private BigDecimal shippingFee;
    private LocalDateTime expectedDeliveryAt;
}
