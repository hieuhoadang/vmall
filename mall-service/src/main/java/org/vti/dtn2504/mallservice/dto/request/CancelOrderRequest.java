package org.vti.dtn2504.mallservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CancelOrderRequest {
    @NotBlank(message = "Lý do hủy không được để trống")
    private String cancelReason;
}
