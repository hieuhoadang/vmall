package org.vti.dtn2504.usermanager.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WalletTransactionResponse {
    private Long id;
    private String type; // DEPOSIT, WITHDRAW, PAYMENT, REFUND, ADJUST
    private BigDecimal amount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private String description;
    private Long orderId;
    private LocalDateTime createdAt;
}
