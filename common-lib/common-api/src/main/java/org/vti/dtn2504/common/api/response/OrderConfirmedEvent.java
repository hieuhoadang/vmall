package org.vti.dtn2504.common.api.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderConfirmedEvent {
    private Long orderId;
    private String orderNumber;
    private Long userId;
    private String userName;
    private String userEmail; // add
    private String userPhone;
    private String shippingAddress;
    private BigDecimal finalAmount;
    private BigDecimal codAmount;
    private LocalDateTime confirmedAt;
}
