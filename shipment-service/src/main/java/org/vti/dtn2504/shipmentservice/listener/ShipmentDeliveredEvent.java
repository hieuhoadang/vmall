package org.vti.dtn2504.shipmentservice.listener;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShipmentDeliveredEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long shipmentId;
    private Long orderId;
    private String trackingNumber;
    private Long shipperId;
    private String shipperName;

    // Thông tin customer để gửi notification
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;

    private BigDecimal codAmount;
    private LocalDateTime deliveredAt;
}
