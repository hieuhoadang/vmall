package org.vti.dtn2504.mallservice.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderResponse {
    private Long orderId;
    private String orderNumber;
    private String status;
    private String paymentStatus;
    private String paymentMethod;
    private String trackingNumber;
    private BigDecimal finalAmount;
    private LocalDateTime createdAt;
}
