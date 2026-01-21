package org.vti.dtn2504.mallservice.controller;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.dto.request.AddToCartRequest;
import org.vti.dtn2504.mallservice.dto.request.ToggleCartItemRequest;
import org.vti.dtn2504.mallservice.dto.request.UpdateCartItemsRequest;
import org.vti.dtn2504.mallservice.dto.response.CartResponse;
import org.vti.dtn2504.mallservice.service.CartService;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart() {
        CartResponse cart = cartService.getCart();
        return ResponseEntity.ok(ApiResponse.success(cart, "Lấy giỏ hàng thành công"));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addToCart(
            @Valid @RequestBody AddToCartRequest request
    ) {
        CartResponse cart = cartService.addToCart(request);
        return ResponseEntity.ok(ApiResponse.success(cart, "Thêm vào giỏ hàng thành công"));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateCartItem(
            @Valid @RequestBody UpdateCartItemsRequest request
    ) {
        CartResponse cart = cartService.updateCartItem(request);
        return ResponseEntity.ok(ApiResponse.success(cart, "Cập nhật giỏ hàng thành công"));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<Void>> removeCartItem(@PathVariable Long itemId) {
        cartService.removeCartItem(itemId);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa sản phẩm khỏi giỏ hàng thành công"));
    }

    @DeleteMapping("/clear")
    public ResponseEntity<ApiResponse<Void>> clearCart() {
        cartService.clearCart();
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa giỏ hàng thành công"));
    }

    @PatchMapping("/items/{itemId}/toggle")
    public ResponseEntity<ApiResponse<CartResponse>> toggleCartItemSelection(
            @PathVariable Long itemId,
            @RequestBody ToggleCartItemRequest request) {
        CartResponse cart = cartService.toggleCartItemSelection(itemId, request.getSelected());
        return ResponseEntity.ok(ApiResponse.success(cart, "Cập nhật trạng thái chọn thành công"));
    }

    @PatchMapping("/toggle-all")
    public ResponseEntity<ApiResponse<CartResponse>> toggleAllCartItems(
            @RequestBody ToggleCartItemRequest request) {
        CartResponse cart = cartService.toggleAllCartItems(request.getSelected());
        return ResponseEntity.ok(ApiResponse.success(cart, "Cập nhật tất cả trạng thái chọn thành công"));
    }
}
