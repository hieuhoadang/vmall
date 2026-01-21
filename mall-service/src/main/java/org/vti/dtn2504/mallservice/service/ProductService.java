package org.vti.dtn2504.mallservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.vti.dtn2504.mallservice.dto.request.CreateProductRequest;
import org.vti.dtn2504.mallservice.dto.request.UpdateProductRequest;
import org.vti.dtn2504.mallservice.dto.response.ProductDetailResponse;
import org.vti.dtn2504.mallservice.dto.response.ProductResponse;
import org.vti.dtn2504.mallservice.dto.response.ReviewResponse;
import org.vti.dtn2504.mallservice.entity.Product;
import org.vti.dtn2504.mallservice.entity.ProductImage;
import org.vti.dtn2504.mallservice.entity.Review;
import org.vti.dtn2504.mallservice.repository.ProductRepository;
import org.vti.dtn2504.mallservice.repository.ReviewRepository;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ProductService {
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;

    public Page<ProductResponse> getAllProducts(Pageable pageable)
    {
        Page<Product> products = productRepository.findByStatusAndIsDeletedFalse("ACTIVE",pageable);
        return products.map(product -> new ProductResponse());
    }

    public ProductDetailResponse getProductDetail(Long id){
        Product product = productRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(()-> new RuntimeException("Không tìm thấy sản phẩm"));
        if(!"ACTIVE".equals(product.getStatus())){
            throw new RuntimeException("Sản phẩm không còn bán");
        }
        return buildProductDetailResponse(product);
    }

    public ProductDetailResponse getProductBySlug(String slug){
        Product product = productRepository.findBySlugAndIsDeletedFalse(slug)
                .orElseThrow(()-> new RuntimeException("Sản phẩm không tồn tại"));
        if(!"ACTIVE".equals(product.getStatus())){
            throw new RuntimeException("Sản phẩm không còn bán");
        }

        return buildProductDetailResponse(product);
    }

    public Page<ProductResponse> searchProducts(String keyword, Pageable pageable) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts(pageable);
        }

        Page<Product> products = productRepository.searchProducts(keyword.trim(), pageable);
        return products.map(this::toProductResponse);
    }

    public Page<ProductResponse> filterByPrice(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        if (minPrice == null) minPrice = BigDecimal.ZERO;
        if (maxPrice == null) maxPrice = new BigDecimal("999999999");
        log.info("Filtering products by price: {} - {}, page: {}, size: {}",
                minPrice, maxPrice, pageable.getPageNumber(), pageable.getPageSize());
        Page<Product> products = productRepository.findByPriceRange(minPrice, maxPrice, pageable);
        log.info("Found {} products, total: {}, total pages: {}",
                products.getNumberOfElements(), products.getTotalElements(), products.getTotalPages());
        return products.map(this::toProductResponse);
    }

    public List<ProductResponse> getSuggestedProducts(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Collections.emptyList();
        }

        Pageable pageable = PageRequest.of(0, 5);
        Page<Product> products = productRepository.searchProducts(keyword.trim(), pageable);

        return products.getContent().stream()
                .map(this::toProductResponse)
                .collect(Collectors.toList());
    }

    // ADMIN
    Product product;
    public ProductResponse updateProduct(Long id, UpdateProductRequest request,  List<MultipartFile> images) {
        product = productRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại"));
        if(images != null && !images.isEmpty()){
            validateImages(images);
        }
        if (request.getSku() != null) {
            product.setSku(request.getSku());
        }
        if (request.getName() != null) {
            product.setName(request.getName());
            product.setSlug(generateSlug(request.getName()));
        }
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getPrice() != null) product.setPrice(request.getPrice());
        if (request.getStock() != null) product.setStock(request.getStock());
        if (request.getStatus() != null) product.setStatus(request.getStatus());

        if (images != null && !images.isEmpty()) {
            // Xóa ảnh cũ trong database
            if (product.getImages() != null && !product.getImages().isEmpty()) {
                // Lưu đường dẫn ảnh cũ để xóa file vật lý
                List<String> oldImagePaths = product.getImages().stream()
                        .map(ProductImage::getImageUrl)
                        .collect(Collectors.toList());

                // Xóa ảnh cũ khỏi database
                product.getImages().clear();
                productRepository.save(product);
                deleteOldImageFiles(id, oldImagePaths);
            }

            // Upload ảnh mới
            uploadImagesInternal(product, images);

            product = productRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại"));
        }
        product = productRepository.save(product);
        log.info("Updated product: {}", product.getId());

        return toProductResponse(product);
    }

    public void deleteProduct(Long id) {
        product = productRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại"));

        productRepository.delete(product);
        log.info("Deleted product: {}", id);
    }

    @Transactional
    public ProductResponse createProductWithImages(CreateProductRequest request, List<MultipartFile> images) {
        // validate images
        if(images != null && !images.isEmpty()){
            validateImages(images);
        }

        String slug = generateSlug(request.getName());

        product = Product.builder()
                .sku(request.getSku())
                .name(request.getName())
                .slug(slug)
                .description(request.getDescription())
                .price(request.getPrice())
                .stock(request.getStock())
                .status("ACTIVE")
                .build();
        product = productRepository.save(product);
        log.info("Tạo sản phẩm thành công: {}", product.getId());
        //upload ảnh
        if(images != null && !images.isEmpty()){
            uploadImagesInternal(product, images);
        }
        return toProductResponse(product);
    }


    public List<String> uploadImages(Long productId, List<MultipartFile> images) {
        product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(()-> new RuntimeException("Sản phẩm không tồn tại"));
        if(images == null || images.isEmpty()){
            throw new RuntimeException("Không có ảnh nào được tải lên");
        }
        validateImages(images);
        return uploadImagesInternal(product, images);
    }

    @Transactional
    public void deleteProductImage(Long productId, Long imageId) {
        Product product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại"));

        ProductImage imageToDelete = product.getImages().stream()
                .filter(img -> img.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Ảnh không tồn tại"));

        // Xóa file vật lý
        try {
            Path filePath = Paths.get("uploads/products/" + productId)
                    .resolve(Paths.get(imageToDelete.getImageUrl()).getFileName());
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.warn("Không thể xóa file ảnh: {}", imageToDelete.getImageUrl(), e);
        }

        // Xóa trong database
        product.getImages().remove(imageToDelete);
        productRepository.save(product);
    }



    public Page<ProductResponse> getAllProductsForAdmin(Pageable pageable) {
        Page<Product> products = productRepository.findAll(pageable);
        return products.map(this::toProductResponse);
    }

    //===================================================================================

    private List<String> uploadImagesInternal(Product product, List<MultipartFile> images) {
        if (product.getImages() == null) {
            product.setImages(new ArrayList<>());
        }

        List<String> uploadedUrls = new ArrayList<>();
        for (int i = 0; i < images.size(); i++) {
            MultipartFile file = images.get(i);

            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                    ? originalFilename.substring(originalFilename.lastIndexOf(".")) : ".jpg";

            String fileName = product.getId() + "_" + System.currentTimeMillis() + "_" + i + extension;
            Path directory = Paths.get("uploads/products/" + product.getId());
            Path fullPath = directory.resolve(fileName);

            try{
                Files.createDirectories(directory);
                Files.copy(file.getInputStream(), fullPath, StandardCopyOption.REPLACE_EXISTING);

                String imageUrl = "/uploads/products/" + product.getId() + "/" + fileName;
                ProductImage productImage = ProductImage.builder()
                        .imageUrl(imageUrl)
                        .isPrimary(product.getImages().isEmpty() && i == 0)
                        .orderIndex(product.getImages().size() + i)
                        .build();
                product.addImage(productImage);
                uploadedUrls.add(imageUrl);
                log.info("Đã tải ảnh: {} cho sản phẩm {}", imageUrl, product.getId());
            }
            catch (IOException e){
                log.error("Lỗi tải ảnh: {}", originalFilename, e);
                throw new RuntimeException("Lỗi lưu file: " + originalFilename, e);
            }
        }

        productRepository.save(product);
        return uploadedUrls;
    }


    // Xoá ảnh cũ
    private void deleteOldImageFiles(Long productId, List<String> imagePaths) {
        for (String imagePath : imagePaths) {
            try {
                Path filePath = Paths.get("uploads/products/" + productId)
                        .resolve(Paths.get(imagePath).getFileName());
                Files.deleteIfExists(filePath);
                log.info("Đã xóa ảnh cũ: {}", filePath);
            } catch (IOException e) {
                log.warn("Không thể xóa ảnh cũ: {}", imagePath, e);
            }
        }
    }

    private void validateImages(List<MultipartFile> images) {

        if (images == null || images.isEmpty()) {
            throw new RuntimeException("Không có ảnh nào được tải lên");
        }

        for (MultipartFile file : images) {

            if (file == null || file.isEmpty()) {
                throw new RuntimeException("File ảnh rỗng");
            }

            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new RuntimeException(
                        "File không phải ảnh: " + file.getOriginalFilename());
            }

            String filename = file.getOriginalFilename();
            if (filename == null || !filename.matches("(?i).*\\.(jpg|jpeg|png|webp)$")) {
                throw new RuntimeException(
                        "Định dạng file không hợp lệ: " + filename);
            }
        }
    }

    private ProductResponse toProductResponse(Product product) {
        Double avgRating = reviewRepository.getAverageRatingByProductId(product.getId());
        Long totalReviews = reviewRepository.countByProductId(product.getId());

        List<String> imageUrls = product.getImages().stream()
                .sorted(Comparator.comparing(ProductImage::getOrderIndex))
                .map(ProductImage::getImageUrl)
                .collect(Collectors.toList());
        return ProductResponse.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .slug(product.getSlug())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .status(product.getStatus())
                .averageRating(avgRating != null ? avgRating : 0.0)
                .totalReviews(totalReviews != null ? totalReviews : 0L)
                .imageUrls(imageUrls)
                .build();
    }

    private ProductDetailResponse buildProductDetailResponse(Product product) {
        Double avgRating = reviewRepository.getAverageRatingByProductId(product.getId());
        Long totalReviews = reviewRepository.countByProductId(product.getId());

        // Get recent reviews (top 5)
        List<Review> reviews = reviewRepository.findByProductIdOrderByCreatedAt(product.getId())
                .stream()
                .limit(5)
                .collect(Collectors.toList());

        List<ReviewResponse> reviewResponses = reviews.stream()
                .map(this::toReviewResponse)
                .collect(Collectors.toList());

        List<String> imageUrls = product.getImages().stream()
                .sorted(Comparator.comparing(ProductImage::getOrderIndex))
                .map(ProductImage::getImageUrl)
                .collect(Collectors.toList());

        return ProductDetailResponse.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .slug(product.getSlug())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .status(product.getStatus())
                .averageRating(avgRating != null ? avgRating : 0.0)
                .totalReviews(totalReviews != null ? totalReviews : 0L)
                .recentReviews(reviewResponses)
                .imagesUrl(imageUrls)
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

    private String generateSlug(String name) {
        return name.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .trim();
    }
}
