package org.vti.dtn2504.mallservice.dto.request;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ToggleCartItemRequest {
    @NotNull(message = "Trạng thái không được để trống")
    private Boolean selected;
}
