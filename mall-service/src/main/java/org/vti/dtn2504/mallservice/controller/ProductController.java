package org.vti.dtn2504.mallservice.controller;

import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.dto.request.CreateProductRequest;
import org.vti.dtn2504.mallservice.dto.request.UpdateProductRequest;
import org.vti.dtn2504.mallservice.dto.response.ProductDetailResponse;
import org.vti.dtn2504.mallservice.dto.response.ProductResponse;
import org.vti.dtn2504.mallservice.service.ProductService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("ASC") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<ProductResponse> products = productService.getAllProducts(pageable);
        return ResponseEntity.ok(ApiResponse.success(products, "Lấy danh sách sản phẩm thành công"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductById(@PathVariable Long id) {
        ProductDetailResponse product = productService.getProductDetail(id);
        return ResponseEntity.ok(ApiResponse.success(product, "Lấy thông tin sản phẩm thành công"));
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<ApiResponse<ProductDetailResponse>> getProductBySlug(@PathVariable String slug) {
        ProductDetailResponse product = productService.getProductBySlug(slug);
        return ResponseEntity.ok(ApiResponse.success(product, "Lấy thông tin sản phẩm thành công"));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> searchProducts(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ProductResponse> products = productService.searchProducts(keyword, pageable);
        return ResponseEntity.ok(ApiResponse.success(products, "Tìm kiếm thành công"));
    }

    @GetMapping("/suggest")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getSuggestedProducts(
            @RequestParam String keyword
    ) {
        List<ProductResponse> products = productService.getSuggestedProducts(keyword);
        return ResponseEntity.ok(ApiResponse.success(products, "Lấy gợi ý thành công"));
    }

    @GetMapping("/filter/price")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> filterByPrice(
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ProductResponse> products = productService.filterByPrice(minPrice, maxPrice, pageable);
        return ResponseEntity.ok(ApiResponse.success(products, "Lọc sản phẩm thành công"));
    }

    // ADMIN APIs
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/admin", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Parameter(description = "Mã SKU") @RequestParam(required = false) String sku,
            @Parameter(description = "Tên sản phẩm", required = true) @RequestParam String name,
            @Parameter(description = "Mô tả") @RequestParam(required = false) String description,
            @Parameter(description = "Giá", required = true) @RequestParam BigDecimal price,
            @Parameter(description = "Số lượng", required = true) @RequestParam Integer stock,
            @Parameter(description = "Danh sách ảnh") @RequestPart(value = "images", required = false) List<MultipartFile> images
    ){

        CreateProductRequest request = new CreateProductRequest();
        request.setSku(sku);
        request.setName(name);
        request.setDescription(description);
        request.setPrice(price);
        request.setStock(stock);

        ProductResponse product = productService.createProductWithImages(request, images);
        return ResponseEntity.ok(ApiResponse.success(product, "Tạo sản phẩm thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(value = "/admin/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Parameter(description = "Mã SKU") @RequestParam(required = false) String sku,
            @Parameter(description = "Tên sản phẩm") @RequestParam(required = false) String name,
            @Parameter(description = "Mô tả") @RequestParam(required = false) String description,
            @Parameter(description = "Giá") @RequestParam(required = false) BigDecimal price,
            @Parameter(description = "Số lượng") @RequestParam(required = false) Integer stock,
            @Parameter(description = "Trạng thái") @RequestParam(required = false) String status,
            @RequestPart(value = "images", required = false) List<MultipartFile> images
    ) {
        UpdateProductRequest request = new UpdateProductRequest();
        request.setSku(sku);
        request.setName(name);
        request.setDescription(description);
        request.setPrice(price);
        request.setStock(stock);
        request.setStatus(status);
        ProductResponse product = productService.updateProduct(id, request, images);
        return ResponseEntity.ok(ApiResponse.success(product, "Cập nhật sản phẩm thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa sản phẩm thành công"));
    }

    // upload ảnh
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(value = "/admin/{productId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<String>>> uploadImages (@PathVariable Long productId, @RequestPart("images")List<MultipartFile> images) {
        List<String> uploadUrls = productService.uploadImages(productId, images);
        return ResponseEntity.ok(ApiResponse.success(uploadUrls,"Tải lên ảnh sản phẩm thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/{productId}/images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteProductImage(
            @PathVariable Long productId,
            @PathVariable Long imageId) {

        productService.deleteProductImage(productId, imageId);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa ảnh thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/all")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getAllProductsForAdmin(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ProductResponse> products = productService.getAllProductsForAdmin(pageable);
        return ResponseEntity.ok(ApiResponse.success(products, "Lấy danh sách sản phẩm thành công"));
    }
}
