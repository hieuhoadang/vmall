package org.vti.dtn2504.mallservice.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCartItemsRequest {

    @NotEmpty(message = "Danh sách item không được rỗng")
    private List<UpdateCartItemRequest> items;
}
