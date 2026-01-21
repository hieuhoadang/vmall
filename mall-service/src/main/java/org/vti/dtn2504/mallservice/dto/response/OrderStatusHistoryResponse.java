package org.vti.dtn2504.mallservice.dto.response;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusHistoryResponse {
    private Long id;
    private String status;
    private String note;
    private LocalDateTime createdAt;
}
