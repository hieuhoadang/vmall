package org.vti.dtn2504.usermanager.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class WalletWithdrawRequest {
    @DecimalMin(value = "1000", message = "Số tiền rút tối thiểu là 1000")
    private BigDecimal amount;
    private String bankName;
    @Pattern(regexp = "\\d{8,20}", message = "Số tài khoản không hợp lệ")
    private String bankAccount;
    @NotBlank(message = "Chủ tài khoản không được để trống")
    private String bankHolderName;

    private String description;
}
