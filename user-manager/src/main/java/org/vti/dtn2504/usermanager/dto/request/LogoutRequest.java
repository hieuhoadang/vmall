package org.vti.dtn2504.usermanager.dto.request;

import lombok.Data;

@Data
public class LogoutRequest {
    private String refreshToken;
}
