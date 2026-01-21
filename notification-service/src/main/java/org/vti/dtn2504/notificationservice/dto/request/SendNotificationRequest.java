package org.vti.dtn2504.notificationservice.dto.request;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendNotificationRequest {
    private Long orderId;
    private Long userId;

    @NotBlank(message = "Type không được để trống")
    private String type;

    @NotBlank(message = "Channel không được để trống")
    private String channel;

    @NotBlank(message = "Recipient không được để trống")
    private String recipient;

    @NotBlank(message = "Content không được để trống")
    private String content;
}
