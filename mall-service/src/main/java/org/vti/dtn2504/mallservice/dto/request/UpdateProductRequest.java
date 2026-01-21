package org.vti.dtn2504.mallservice.dto.request;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProductRequest {
    private String sku;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer stock;
    private String status;
    private List<String> imagesUrl;
}
