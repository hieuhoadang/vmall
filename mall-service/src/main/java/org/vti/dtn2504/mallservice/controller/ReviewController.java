package org.vti.dtn2504.mallservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.dto.request.CreateReviewRequest;
import org.vti.dtn2504.mallservice.dto.response.ProductReviewSummary;
import org.vti.dtn2504.mallservice.dto.response.ReviewResponse;
import org.vti.dtn2504.mallservice.service.ReviewService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ReviewResponse>> createReview(
            @Valid @ModelAttribute CreateReviewRequest request
    ) {
        ReviewResponse review = reviewService.createReview(request);
        return ResponseEntity.ok(ApiResponse.success(review, "Tạo đánh giá thành công"));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> getProductReviews(
            @PathVariable Long productId
    ) {
        List<ReviewResponse> reviews = reviewService.getProductReviews(productId);
        return ResponseEntity.ok(ApiResponse.success(reviews, "Lấy danh sách đánh giá thành công"));
    }

    @GetMapping("/product/{productId}/summary")
    public ResponseEntity<ApiResponse<ProductReviewSummary>> getProductReviewSummary(
            @PathVariable Long productId
    ) {
        ProductReviewSummary summary = reviewService.getProductReviewSummary(productId);
        return ResponseEntity.ok(ApiResponse.success(summary, "Lấy thống kê đánh giá thành công"));
    }
}
