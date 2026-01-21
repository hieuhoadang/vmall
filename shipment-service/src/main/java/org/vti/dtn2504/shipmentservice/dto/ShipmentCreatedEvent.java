package org.vti.dtn2504.shipmentservice.dto;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentCreatedEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long shipmentId;
    private Long orderId;
    private String trackingNumber;
    private BigDecimal shippingFee;
    private LocalDateTime expectedDeliveryAt;
    private LocalDateTime createdAt;
}
