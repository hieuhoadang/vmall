package org.vti.dtn2504.usermanager.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserBankAccountResponse {
    private Long id;
    private String bankName;
    private String bankAccount;
    private String bankHolderName;
    private boolean isVerified;
    private LocalDateTime lastUsedAt;
    private LocalDateTime verifiedAt;
}
