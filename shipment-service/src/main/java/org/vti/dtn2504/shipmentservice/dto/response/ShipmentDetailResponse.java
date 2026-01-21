package org.vti.dtn2504.shipmentservice.dto.response;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentDetailResponse {
    private Long id;
    private Long orderId;
    private String trackingNumber;
    private String customerName;
    private String customerPhone;
    private String shippingAddress;
    private BigDecimal codAmount;
    private BigDecimal shippingFee;
    private Integer weightGrams;
    private String carrier;
    private String status;

    // Shipper info - lấy từ assignment
    private Long assignedShipperId;
    private String assignedBy; // ADMIN / SELF_PICKUP

    private LocalDateTime assignedAt;
    private LocalDateTime pickedAt;
    private LocalDateTime shippingAt;
    private LocalDateTime expectedDeliveryAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime failedAt;
    private String failureReason;
    private LocalDateTime createdAt;
}
