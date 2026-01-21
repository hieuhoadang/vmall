package org.vti.dtn2504.shipmentservice.dto.response;

import lombok.*;

@Data
@Builder
public class OrderDetailResponse {
    private Long orderId;
    private String orderNumber;
    private Long userId;

    private String userName;
    private String userEmail;
    private String userPhone;
    private String shippingAddress;

    private String status;
    private String paymentStatus;
    private String paymentMethod;

    private String codApprovalStatus;
}
