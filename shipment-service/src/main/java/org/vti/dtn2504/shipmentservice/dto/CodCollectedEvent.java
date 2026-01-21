package org.vti.dtn2504.shipmentservice.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CodCollectedEvent {
    private Long orderId;
    private Long shipmentId;
    private BigDecimal codAmount;
    private Long shipperId;
    private LocalDateTime collectedAt;

}
