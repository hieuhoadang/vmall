package org.vti.dtn2504.mallservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.collection.spi.PersistentBag;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.client.UserManagerClient;
import org.vti.dtn2504.mallservice.dto.request.CreateReviewRequest;
import org.vti.dtn2504.mallservice.dto.response.ProductReviewSummary;
import org.vti.dtn2504.mallservice.dto.response.ReviewResponse;
import org.vti.dtn2504.mallservice.dto.response.UserProfileResponse;
import org.vti.dtn2504.mallservice.entity.Order;
import org.vti.dtn2504.mallservice.entity.Product;
import org.vti.dtn2504.mallservice.entity.Review;
import org.vti.dtn2504.mallservice.repository.OrderRepository;
import org.vti.dtn2504.mallservice.repository.ProductRepository;
import org.vti.dtn2504.mallservice.repository.ReviewRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserManagerClient userManagerClient;

    public ReviewResponse createReview (CreateReviewRequest request) {
        Long userId = getCurrentUserId();
        Product product = productRepository.findByIdAndIsDeletedFalse(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));

        Order order = orderRepository.findById(request.getOrderId())
                .orElseThrow(()-> new RuntimeException("Đơn hàng không tồn tại"));
        if(!order.getUserId().equals(userId)) {
            throw new RuntimeException("Đơn hàng không thuộc về bạn");
        }
        if(!"DELIVERED".equals(order.getStatus())) {
            throw new RuntimeException("Chỉ có thế đánh giá sau khi đơn hàng đã được giao");
        }
        boolean productInOrder = order.getItems().stream()
                .anyMatch(i -> i.getProductId().equals(request.getProductId()));

        if(!productInOrder) {
            throw new RuntimeException("Sản phẩm không có trong đơn hàng của bạn");
        }

        if (reviewRepository.existsByUserIdAndProductIdAndOrderId(
                userId, request.getProductId(), request.getOrderId())) {
            throw new RuntimeException("Bạn đã đánh giá sản phẩm này rồi");
        }

        List<String> imageUrls = uploadReviewImages(request.getImages());

        Review review = Review.builder()
                .productId(request.getProductId())
                .userId(userId)
                .orderId(request.getOrderId())
                .rating(request.getRating())
                .content(request.getContent())
                .imageUrls(imageUrls)
                .build();
        review = reviewRepository.save(review);
        log.info("Created review {} for product {} by user {}", review.getId(), product.getId(), userId);
        return toReviewResponse(review);
    }

    public List<ReviewResponse> getProductReviews(Long productId) {
        List<Review> reviews = reviewRepository.findByProductIdOrderByCreatedAt(productId);
        return reviews.stream()
                .map(this::toReviewResponse)
                .collect(Collectors.toList());
    }

    public ProductReviewSummary getProductReviewSummary(Long productId) {
        List<Review> reviews = reviewRepository.findByProductIdOrderByCreatedAt(productId);
        Double avgRating = reviewRepository.getAverageRatingByProductId(productId);
        Long totalReviews = reviewRepository.countByProductId(productId);

        Map<Integer,Long> distribution = reviews.stream().collect(Collectors.groupingBy(Review::getRating, Collectors.counting()));

        return ProductReviewSummary.builder()
                .productId(productId)
                .averageRating(avgRating !=null ? avgRating : 0.0)
                .totalReviews(totalReviews !=null ? totalReviews : 0L)
                .ratingDistribution(distribution)
                .build();
    }

    private ReviewResponse toReviewResponse(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .productId(review.getProductId())
                .userId(review.getUserId())
                .userName("User " + review.getUserId())
                .orderId(review.getOrderId())
                .rating(review.getRating())
                .content(review.getContent())
                .imageUrl(review.getImageUrls())
                .createdAt(review.getCreatedAt())
                .build();
    }

    private Long getCurrentUserId() {
        ApiResponse<UserProfileResponse> response = userManagerClient.getCurrentUser();
        if (response.getData() == null) {
            throw new RuntimeException("Không thể lấy thông tin người dùng");
        }
        return response.getData().getId();
    }

    private List<String> uploadReviewImages(List<MultipartFile> images) {

        List<String> uploadedUrls = new ArrayList<>();

        Path directory = Paths.get("uploads/reviews");

        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new RuntimeException("Không thể tạo thư mục uploads/reviews", e);
        }

        for (int i = 0; i < images.size(); i++) {

            MultipartFile file = images.get(i);
            if (file == null || file.isEmpty()) continue;

            String originalFilename = file.getOriginalFilename();
            String extension = (originalFilename != null && originalFilename.contains("."))
                    ? originalFilename.substring(originalFilename.lastIndexOf("."))
                    : ".jpg";

            String fileName = System.currentTimeMillis() + "_" + i + extension;
            Path fullPath = directory.resolve(fileName);

            try {
                Files.copy(file.getInputStream(), fullPath, StandardCopyOption.REPLACE_EXISTING);

                String imageUrl = "/uploads/reviews/" + fileName;
                uploadedUrls.add(imageUrl);

                log.info("Đã tải ảnh review: {}", imageUrl);

            } catch (IOException e) {
                log.error("Lỗi tải ảnh: {}", originalFilename, e);
                throw new RuntimeException("Lỗi lưu file: " + originalFilename, e);
            }
        }

        return uploadedUrls;
    }
}
