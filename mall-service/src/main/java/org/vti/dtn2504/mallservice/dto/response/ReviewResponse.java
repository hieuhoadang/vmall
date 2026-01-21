package org.vti.dtn2504.mallservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponse {
    private Long id;
    private Long productId;
    private Long userId;
    private String userName; // Lấy từ user-manager
    private Long orderId;
    private Integer rating;
    private String content;
    @Builder.Default
    private List<String> imageUrl = new ArrayList<>();
    private LocalDateTime createdAt;
}
