package org.vti.dtn2504.usermanager.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminBankAccountRequest {
    private Long userId;

    @NotBlank(message = "Tên ngân hàng không được để trống")
    @Size(max = 100)
    private String bankName;

    @Pattern(regexp = "\\d{8,16}", message = "Số tài khoản không hợp lệ")
    private String bankAccount;

    @NotBlank(message = "Chủ tài khoản không được để trống")
    @Size(max = 100)
    private String bankHolderName;

    private Boolean isVerified = false;
}
