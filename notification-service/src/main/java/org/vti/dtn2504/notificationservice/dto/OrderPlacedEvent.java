package org.vti.dtn2504.notificationservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderPlacedEvent implements Serializable {
    private static final long SERIAL_VERSION_UID = 1L;

    private Long orderId;
    private String orderNumber;
    private Long userId;
    private String userName;
    private String userEmail;
    private String userPhone;
    private String shippingAddress;
    private BigDecimal finalAmount;
    private String paymentMethod;
    private LocalDateTime createdAt;
}
