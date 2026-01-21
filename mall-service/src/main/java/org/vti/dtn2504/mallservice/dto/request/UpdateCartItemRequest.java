package org.vti.dtn2504.mallservice.dto.request;

import jakarta.validation.constraints.Min;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCartItemRequest {

    private Long itemId;
    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    private Integer quantity;
}
