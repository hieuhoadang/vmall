package org.vti.dtn2504.mallservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.client.UserManagerClient;
import org.vti.dtn2504.mallservice.dto.request.AddToCartItemRequest;
import org.vti.dtn2504.mallservice.dto.request.AddToCartRequest;
import org.vti.dtn2504.mallservice.dto.request.UpdateCartItemRequest;
import org.vti.dtn2504.mallservice.dto.request.UpdateCartItemsRequest;
import org.vti.dtn2504.mallservice.dto.response.CartItemResponse;
import org.vti.dtn2504.mallservice.dto.response.CartResponse;
import org.vti.dtn2504.mallservice.dto.response.UserProfileResponse;
import org.vti.dtn2504.mallservice.entity.Cart;
import org.vti.dtn2504.mallservice.entity.CartItem;
import org.vti.dtn2504.mallservice.entity.Product;
import org.vti.dtn2504.mallservice.entity.ProductImage;
import org.vti.dtn2504.mallservice.repository.CartItemRepository;
import org.vti.dtn2504.mallservice.repository.CartRepository;
import org.vti.dtn2504.mallservice.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final UserManagerClient userManagerClient;

    public CartResponse getCart() {
        Long userId = getCurrentUserId();
        Cart cart = getOrCreateCart(userId);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse addToCart (AddToCartRequest request) {
        Long userId = getCurrentUserId();
        Cart cart = getOrCreateCart(userId);

        for (AddToCartItemRequest itemRequest : request.getItems()) {

            Product product = productRepository
                    .findByIdAndIsDeletedFalse(itemRequest.getProductId())
                    .orElseThrow(() ->
                            new RuntimeException("Sản phẩm không tồn tại"));

            if (!"ACTIVE".equals(product.getStatus())) {
                throw new RuntimeException(
                        "Sản phẩm " + product.getName() + " không còn bán");
            }

            int quantityToAdd = itemRequest.getQuantity();

            Optional<CartItem> existingItem =
                    cartItemRepository.findByCartIdAndProductId(
                            cart.getId(), product.getId());

            int totalQuantity =
                    existingItem.map(CartItem::getQuantity).orElse(0)
                            + quantityToAdd;

            // validate stock
            if (totalQuantity > product.getStock()) {
                throw new RuntimeException(
                        "Sản phẩm " + product.getName()
                                + " chỉ còn " + product.getStock());
            }

            if (existingItem.isPresent()) {
                CartItem cartItem = existingItem.get();
                cartItem.setQuantity(totalQuantity);
                cartItemRepository.save(cartItem);
            } else {
                CartItem newItem = CartItem.builder()
                        .cart(cart)
                        .productId(product.getId())
                        .quantity(quantityToAdd)
                        .selected(false)
                        .build();
                cartItemRepository.save(newItem);
            }
        }

        cart.touch();
        cartRepository.save(cart);
        return buildCartResponse(cart);
    }

    public CartResponse updateCartItem (UpdateCartItemsRequest request) {
        Long userId = getCurrentUserId();
        Cart cart = getOrCreateCart(userId);
        for(UpdateCartItemRequest item : request.getItems())
        {
            CartItem cartItem = cartItemRepository.findById(item.getItemId())
                    .orElseThrow(()->new RuntimeException("Cart item không tồn tại"));
            if(!cartItem.getCart().getId().equals(cart.getId())) {
                throw new RuntimeException("Item không thuộc giỏ hàng của bạn");
            }
            if(item.getQuantity() == 0)
            {
                cartItemRepository.delete(cartItem);
                continue;
            }
            Product product = productRepository.findByIdAndIsDeletedFalse(cartItem.getProductId())
                    .orElseThrow(()-> new RuntimeException("Sản phẩm không tồn tại"));
            if(!"ACTIVE".equals(product.getStatus())) {
                throw new RuntimeException("Sản phẩm " + product.getName() + " không còn bán");
            }
            if (item.getQuantity() > product.getStock()) {
                throw new RuntimeException(
                        "Sản phẩm chỉ còn " + product.getStock());
            }

            cartItem.setQuantity(item.getQuantity());
            cartItemRepository.save(cartItem);
        }

        cart.touch();
        cartRepository.save(cart);
        return buildCartResponse(cart);
    }

    public void removeCartItem (Long itemId) {
        Long userId = getCurrentUserId();
        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(()-> new RuntimeException("Item không tồn tại trong kho"));
        if(!item.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException("Item không thuộc giỏ hàng của bạn");
        }
        cartItemRepository.delete(item);
        cart.touch();
        cartRepository.save(cart);
        log.info("Đã xóa mặt hàng trong giỏ hàng {} cho người dùng {}", itemId, userId);
    }

    @Transactional
    public void clearCart() {
        Long userId = getCurrentUserId();
        Cart cart = getOrCreateCart(userId);
        clearCartInternal(cart);
    }

    @Transactional
    public CartResponse toggleCartItemSelection(Long itemId, Boolean selected) {
        Long userId = getCurrentUserId();
        Cart cart = getOrCreateCart(userId);

        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item không tồn tại"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException("Item không thuộc giỏ hàng của bạn");
        }

        item.setSelected(selected);
        cartItemRepository.save(item);

        // Update lastUpdatedAt
        cart.touch();
        cartRepository.save(cart);

        log.info("Toggled cart item {} selection to {} for user {}", itemId, selected, userId);

        return buildCartResponse(cart);
    }

    /**
     * Chọn/bỏ chọn tất cả items trong giỏ hàng
     */
    @Transactional
    public CartResponse toggleAllCartItems(Boolean selected) {
        Long userId = getCurrentUserId();
        Cart cart = getOrCreateCart(userId);

        for (CartItem item : cart.getItems()) {
            item.setSelected(selected);
        }

        cartItemRepository.saveAll(cart.getItems());

        // Update lastUpdatedAt
        cart.touch();
        cartRepository.save(cart);

        log.info("Toggled all cart items to {} for user {}", selected, userId);

        return buildCartResponse(cart);
    }

    /**
     * Lấy danh sách items đã chọn để checkout
     */
    @Transactional()
    public List<CartItem> getSelectedItems(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return cart.getItems().stream()
                .filter(CartItem::getSelected)
                .collect(Collectors.toList());
    }

    public void clearCartInternal(Cart cart) {

        cartItemRepository.deleteAllByCartId(cart.getId());
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserIdWithItems(userId)
                .orElseGet(() -> {
                    Cart newCart = Cart.builder()
                            .userId(userId)
                            .build();
                    return cartRepository.save(newCart);
                });
    }



    private CartResponse buildCartResponse(Cart cart) {
        List<CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalItems = 0;
        for (CartItem item : cart.getItems()) {
            Product product = productRepository.findByIdAndIsDeletedFalse(item.getProductId())
                    .orElse(null);

            if (product != null && "ACTIVE".equals(product.getStatus())) {
                BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                String productImage = product.getImages().stream()
                                .filter(ProductImage::getIsPrimary)
                                        .map(ProductImage::getImageUrl)
                                                .findFirst()
                        .orElse(product.getImages().stream()
                                .map(ProductImage::getImageUrl)
                                .findFirst()
                                .orElse("https://placehold.co/300x300"));
                CartItemResponse itemResponse= CartItemResponse.builder()
                        .id(item.getId())
                        .productId(product.getId())
                        .productName(product.getName())
                        .productImage(productImage)
                        .productPrice(product.getPrice())
                        .quantity(item.getQuantity())
                        .subtotal(subtotal)
                        .availableStock(product.getStock())
                        .selected(item.getSelected())
                        .build();
                itemResponses.add(itemResponse);
                if(item.getSelected())
                {
                    totalAmount = totalAmount.add(subtotal);
                    totalItems += item.getQuantity();
                }
            }
        }

        return CartResponse.builder()
                .cartId(cart.getId())
                .userId(cart.getUserId())
                .items(itemResponses)
                .totalAmount(totalAmount)
                .totalItems(totalItems)
                .build();
    }

    private Long getCurrentUserId() {
        ApiResponse<UserProfileResponse> response = userManagerClient.getCurrentUser();
        if (response.getData() == null) {
            throw new RuntimeException("Không thể lấy thông tin người dùng");
        }
        return response.getData().getId();
    }
}
