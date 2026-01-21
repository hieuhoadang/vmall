package org.vti.dtn2504.usermanager.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WalletDepositRequest {
    @DecimalMin(value = "1000", message = "Số tiền nạp tối thiểu là 1000")
    @DecimalMax(value = "30000000", message = "Số tiền nạp tối đa là 30 000 000")
    private BigDecimal amount;

    private String description;
}
