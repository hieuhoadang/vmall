package org.vti.dtn2504.usermanager.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class WalletPaymentResponse {
    private Long transactionId;
    private Long orderId;
    private BigDecimal paidAmount;
    private BigDecimal balanceAfter;
}
