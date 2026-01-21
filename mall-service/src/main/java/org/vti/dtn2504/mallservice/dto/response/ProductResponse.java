package org.vti.dtn2504.mallservice.dto.response;


import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private Long id;
    private String sku;
    private String name;
    private String slug;
    private String description;
    private BigDecimal price;
    private Integer stock;
    private String status;
    private Double averageRating;
    private Long totalReviews;
    @Builder.Default
    private List<String> imageUrls = new ArrayList<>();
}
