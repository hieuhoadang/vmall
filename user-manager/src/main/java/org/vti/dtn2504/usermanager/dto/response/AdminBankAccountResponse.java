package org.vti.dtn2504.usermanager.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminBankAccountResponse {
    private Long id;
    private Long userId;
    private String username;
    private String bankName;
    private String bankAccount;
    private String bankHolderName;
    private boolean isVerified;
    private LocalDateTime lastUsedAt;
    private LocalDateTime createdAt;
}
