package org.vti.dtn2504.notificationservice.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private Long id;
    private Long orderId;
    private Long userId;
    private String type;
    private String channel;
    private String recipient;
    private String status;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
}
