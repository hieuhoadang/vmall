package org.vti.dtn2504.mallservice.dto.request;
 import jakarta.validation.constraints.Min;
 import jakarta.validation.constraints.NotEmpty;
 import lombok.*;

 import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddToCartRequest {
   @NotEmpty(message = "Danh sách sản phẩm không được rỗng")
    private List<AddToCartItemRequest> items;
}
