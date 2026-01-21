package org.vti.dtn2504.usermanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class UserSessionDTO {
    private Long id;
    private String refreshToken;
    private String deviceInfo;
    private String ipAddress;
    private LocalDateTime createdAt;
    private LocalDateTime expiredAt;
    private String username;
}
