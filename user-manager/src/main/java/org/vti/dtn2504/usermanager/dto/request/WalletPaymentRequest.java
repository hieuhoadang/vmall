package org.vti.dtn2504.usermanager.dto.request;

import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WalletPaymentRequest {
    private Long orderId;
    @Positive
    private BigDecimal amount;
}
