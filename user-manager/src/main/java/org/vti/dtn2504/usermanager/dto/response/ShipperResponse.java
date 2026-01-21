package org.vti.dtn2504.usermanager.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShipperResponse {
    private Long id;
    private Long userId;
    private String username;
    private String fullName;
    private String phone;
    private String email;
    private String vehicle;
    private String status;
    private Integer totalDelivered;
    private BigDecimal rating;
    private LocalDateTime createdAt;
}
