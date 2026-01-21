package org.vti.dtn2504.mallservice.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddToCartItemRequest {
    @NotNull
    private Long productId;

    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    private Integer quantity;
}
