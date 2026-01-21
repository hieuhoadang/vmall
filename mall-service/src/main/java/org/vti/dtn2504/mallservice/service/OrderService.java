package org.vti.dtn2504.mallservice.service;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.common.api.response.OrderConfirmedEvent;
import org.vti.dtn2504.mallservice.client.UserManagerClient;
import org.vti.dtn2504.mallservice.dto.OrderCalculation;
import org.vti.dtn2504.mallservice.dto.OrderPlacedEvent;
import org.vti.dtn2504.mallservice.dto.request.*;
import org.vti.dtn2504.mallservice.dto.response.*;
import org.vti.dtn2504.mallservice.entity.*;
import org.vti.dtn2504.mallservice.enums.PaymentMethod;
import org.vti.dtn2504.mallservice.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OrderService {
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final VoucherRepository voucherRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final UserManagerClient userManagerClient;
    private final RabbitTemplate rabbitTemplate;
    private final Environment environment;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CartService cartService;

    // Đặt hàng
    public OrderResponse placedOrder(PlaceOrderRequest request) {
        log.info("Bắt đầu đặt hàng");
        UserProfileResponse user = getUserProfile();
        // lấy giỏ hàng
        List<CartItem> selectedCartItems = cartService.getSelectedItems(user.getId());
        long selectedCount = cartRepository.countSelectedItems(user.getId());
        if(selectedCount == 0)
        {
            throw new RuntimeException("Vui lòng chọn 1 mặt hàng để đặt hàng");
        }

        PaymentMethod  paymentMethod = PaymentMethod.valueOf(request.getPaymentMethod());

        // 1. Tính toán: validate sản phẩm apply voucher
        OrderCalculation calculation = calculateOrderFromCart(selectedCartItems,request.getVoucherCode());

        // 2. TẠO ORDER
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .userId(user.getId())
                .userName(user.getFullName())
                .userEmail(user.getEmail())
                .userPhone(user.getPhone())
                .shippingAddress(request.getShippingAddress())
                .note(request.getNote())
                .subtotal(calculation.getSubtotal())
                .discountAmount(calculation.getDiscount())
                .shippingFee(BigDecimal.ZERO)
                .finalAmount(calculation.getFinalAmount())
                .voucherCode(calculation.getVoucher() != null ? calculation.getVoucher().getCode() : null)
                .status("PENDING")
                .paymentStatus("UNPAID")
                .paymentMethod(paymentMethod.name())
                .build();

        // Gắn items
        Order finalOrder = order;
        calculation.getOrderItems().forEach(item -> item.setOrder(finalOrder));
        order.setItems(calculation.getOrderItems());

        order = orderRepository.save(order);

        log.info("ĐÃ TẠO ORDER THÀNH CÔNG: {}", order.getOrderNumber());

        if(paymentMethod == PaymentMethod.WALLET){
            WalletPaymentRequest paymentRequest = new WalletPaymentRequest();
            paymentRequest.setOrderId(order.getId());
            paymentRequest.setAmount(order.getFinalAmount());
            try{
                ApiResponse<WalletPaymentResponse> walletResponse = userManagerClient.payOrder(paymentRequest);
                if(walletResponse == null || walletResponse.getData() == null){
                    throw new RuntimeException("Thanh toán ví không thành công");
                }
                order.setStatus("PENDING");
                order.setPaymentStatus("PAID");
                order = orderRepository.save(order);
                log.info(
                        "Thanh toán WALLET thành công | orderId={} | paid={} | balanceAfter={}",
                        walletResponse.getData().getOrderId(),
                        walletResponse.getData().getPaidAmount(),
                        walletResponse.getData().getBalanceAfter()
                );
            }catch (Exception e){
                log.error("Thanh toán bằng ví thất bai");
                throw new RuntimeException("Thanh toán bằng ví thất bại");
            }
        }
        // tru kho ( sau khi thanh toan )
        deductProductStock(selectedCartItems);
        // update voucher
        if (calculation.getVoucher() != null) {
            Voucher voucher = calculation.getVoucher();
            voucher.setQuantity(voucher.getQuantity() - 1);
            voucher.setUsedCount(voucher.getUsedCount() + 1);
            voucherRepository.save(voucher);
        }

        // xoa gio hang
        clearSelectedCartItems(user.getId(),selectedCartItems);
        cartService.clearCart();

        try {
            publishOrderPlacedEvent(order);
        } catch (Exception e) {
            log.error("Lỗi gửi ORDER_PLACED event: {}", e.getMessage(), e);
        }

        // response
        return OrderResponse.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .status(order.getStatus())
                .paymentStatus(order.getPaymentStatus())
                .paymentMethod(order.getPaymentMethod())
                .finalAmount(order.getFinalAmount())
                .createdAt(order.getCreatedAt())
                .build();
    }

    private void deductProductStock(List<CartItem> cartItems) {
        for(CartItem item : cartItems) {
            Product product = productRepository
                    .findByIdAndIsDeletedFalse(item.getProductId())
                    .orElseThrow(() ->
                            new RuntimeException("Sản phẩm không tồn tại"));

            if (!"ACTIVE".equals(product.getStatus())) {
                throw new RuntimeException(
                        "Sản phẩm " + product.getName() + " không còn bán"
                );
            }

            if (product.getStock() < item.getQuantity()) {
                throw new RuntimeException(
                        "Không đủ tồn kho cho sản phẩm " + product.getName()
                );
            }

            product.setStock(product.getStock() - item.getQuantity());
            productRepository.save(product);
        }
    }

    // lấy chi tiết đơn hàng
    public OrderDetailResponse getOrderDetail(Long orderId) {
        Long userId = getCurrentUserId();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(()-> new RuntimeException("Đơn hàng không tồn tại"));
        if(!order.getUserId().equals(userId)) {
            throw new RuntimeException("Bạn không có quyền xem đơn hàng này");
        }
        return buildOrderDetailResponse(order);
    }

    // lấy ds đơn hàng
    public Page<OrderResponse> getMyOrders(Pageable pageable) {
        Long userId = getCurrentUserId();
        Page<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return orders.map(order -> toOrderResponse(order,null));
    }

    // lấy đơn hàng theo trạng thái
    public List<OrderResponse> getMyOrdersByStatus(String status) {
        Long userId = getCurrentUserId();
        List<String> validStatus = Arrays.asList("PENDING", "CONFIRMED", "SHIPPING", "DELIVERED", "CANCELLED");
        if(!validStatus.contains(status)) {
            throw new RuntimeException("Trạng thái không hợp lệ");
        }

        List<Order> orders = orderRepository.findByUserIdAndStatus(userId, status);
        return orders.stream().map(order -> toOrderResponse(order,null)).collect(Collectors.toList());
    }

    // Huỷ đơn hàng
    public void cancelOrder(Long orderId, CancelOrderRequest request) {
        Long userId = getCurrentUserId();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(()-> new RuntimeException("Đơn hàng không tồn tại"));

        if(!order.getUserId().equals(userId)) {
            throw new RuntimeException("Bạn không có quyền huỷ đơn hàng này");
        }

        if(!order.getStatus().equals("PENDING") && !order.getStatus().equals("CONFIRMED")) {
            throw new RuntimeException("Không thể huỷ đơn hàng ở trạng thái " + order.getStatus());
        }

        log.info("Hủy đơn hàng {} bởi người dùng {}", orderId, userId);

        restoreProductStock(order);
        restoreVoucher(order);

        order.setStatus("CANCELLED");
        order.setCancelledAt(LocalDateTime.now());
        order.setCancelReason(request.getCancelReason());
        orderRepository.save(order);

        saveOrderStatusHistory(order.getId(), "CANCELLED", request.getCancelReason());

        log.info("Đơn hàng {} đã được hủy thành công", orderId);
    }

    /*
    =================================== ADMIN ====================================
    */

    public Page<OrderDetailResponse> getAllOrders(Pageable pageable) {
        Page<Order> orders = orderRepository.findAll(pageable);
        return orders.map(this::buildOrderDetailResponse);
    }

    public OrderDetailResponse getOrderDetailForAdmin(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(()-> new RuntimeException("Đơn hàng không tồn tại"));
        return buildOrderDetailResponse(order);
    }

    // cập nhật trạng thái đơn hàng
    public void updateOrderStatus(Long orderId, String status, String note) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(()-> new RuntimeException("Đơn hàng không tồn tại"));
        List<String> validStatus = Arrays.asList("PENDING", "CONFIRMED", "SHIPPING", "CANCELLED");
        if(!validStatus.contains(status)) {
            throw new RuntimeException("Trạng thái không hợp lệ");
        }
        String oldStatus = order.getStatus();
        // quản trị viên huỷ đơn
        if("CANCELLED".equals(status) && !"CANCELLED".equals(oldStatus)) {
            restoreProductStock(order);
            restoreVoucher(order);
            order.setCancelledAt(LocalDateTime.now());
            order.setCancelReason(note != null ? note : "Đơn hàng bị huỷ bởi quản trị viên");
        }
        order.setStatus(status);

        LocalDateTime now = LocalDateTime.now();
        switch (status) {
            case "CONFIRMED":
                if (order.getConfirmedAt() == null) {
                    order.setConfirmedAt(now);
                }
                break;
            case "SHIPPING":
                if (order.getShippingAt() == null) {
                    order.setShippingAt(now);
                }
                break;
            case "DELIVERED":
                if (order.getDeliveredAt() == null) {
                    order.setDeliveredAt(now);
                }
                if ("COD".equals(order.getPaymentMethod()) && "UNPAID".equals(order.getPaymentStatus())) {
                    order.setPaymentStatus("PAID");
                    order.setPaidAt(now);
                }
                break;
        }
        orderRepository.save(order);

        // Lưu order vào status history
        saveOrderStatusHistory(orderId, status, note);
        log.info("Đơn hàng đã cập nhật {} trạng thái: {} -> {}", orderId, oldStatus, status);
    }

    // xác nhận thanh toán
    public void confirmPayment(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));
        // WALLET
        if ("WALLET".equals(order.getPaymentMethod())) {
            if ("PAID".equals(order.getPaymentStatus())) {
                // Chỉ confirm order, không confirm payment
                if ("PENDING".equals(order.getStatus())) {
                    order.setStatus("CONFIRMED");
                    order.setConfirmedAt(LocalDateTime.now());
                    orderRepository.save(order);

                    saveOrderStatusHistory(orderId, "CONFIRMED", "Admin xác nhận đơn hàng");
                    publishOrderConfirmedEvent(order);

                    log.info("XÁC NHẬN ORDER WALLET {}", order.getOrderNumber());
                    return;
                }
            }
        }

        // COD thì admin confirm để tạo shipment
        if ("COD".equals(order.getPaymentMethod())) {
            order.setPaymentStatus("UNPAID"); // COD chưa thanh toán

            if ("PENDING".equals(order.getStatus())) {
                order.setStatus("CONFIRMED");
                order.setConfirmedAt(LocalDateTime.now());
                orderRepository.save(order);

                saveOrderStatusHistory(orderId, "CONFIRMED", "Admin xác nhận đơn hàng COD");
                publishOrderConfirmedEvent(order);

                log.info("XÁC NHẬN ORDER COD {}", order.getOrderNumber());
            }
        }

    }

    public void approveCodPayment(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order không tồn tại"));

        if (!"COD".equals(order.getPaymentMethod())) {
            throw new RuntimeException("Order không phải COD");
        }

        if ("PAID".equals(order.getPaymentStatus())) {
            throw new RuntimeException("Order đã được thanh toán");
        }

        order.setPaymentStatus("PAID");
        order.setPaidAt(LocalDateTime.now());

        orderRepository.save(order);

        saveOrderStatusHistory(orderId, "PAID", "Admin duyệt COD sau khi shipper thu tiền");

        log.info("Quản trị viên đã phê duyệt thanh toán COD cho đơn hàng {}", orderId);
    }

    /* *============================================================================
        ============================================================================
        ============================================================================
    * */

    private void publishOrderConfirmedEvent(Order order) {
        OrderConfirmedEvent orderConfirmedEvent = OrderConfirmedEvent.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .userName(order.getUserName())
                .userEmail(order.getUserEmail()) // thêm
                .userPhone(order.getUserPhone())
                .shippingAddress(order.getShippingAddress())
                .finalAmount(order.getFinalAmount()) // thêm
                .codAmount("COD".equalsIgnoreCase(order.getPaymentMethod())
                            ? order.getFinalAmount() : BigDecimal.ZERO
                )
                .confirmedAt(order.getConfirmedAt())
                .build();

        String exchange = environment.getProperty("queue.exchange", "order.events.exchange");
        String routingKey = environment.getProperty("queue.order-confirmed.routing-key", "order.confirmed");

        rabbitTemplate.convertAndSend(
                exchange,
                routingKey,
                orderConfirmedEvent
        );
        log.info("Đã gửi ORDER_CONFIRMED event | orderId={}, routing-key={}",
                order.getId(), routingKey);
    }

     /* *============================================================================
    * */
    private void publishOrderPlacedEvent(Order  order) {
        try{
            OrderPlacedEvent event = OrderPlacedEvent.builder()
                    .orderId(order.getId())
                    .orderNumber(order.getOrderNumber())
                    .userId(order.getUserId())
                    .userName(order.getUserName())
                    .userEmail(order.getUserEmail())
                    .userPhone(order.getUserPhone())
                    .finalAmount(order.getFinalAmount())
                    .paymentMethod(order.getPaymentMethod())
                    .build();

            String exchange = environment.getProperty("queue.exchange","order.events.exchange");
            String routingKey = environment.getProperty("queue.order-placed.routing-key", "order.placed");

        rabbitTemplate.convertAndSend(exchange,routingKey,event);
        log.info("Đã gửi ORDER_PLACED event | orderId={}, routing-key={}",
                order.getId(), routingKey);
        }catch(Exception e){
            log.error("Lỗi gửi ORDER_PLACED event: {}", e.getMessage(), e);
        }
    }



    // Lấy thông tin user từ user-manager
    private UserProfileResponse getUserProfile(){
        ApiResponse<UserProfileResponse> response = userManagerClient.getCurrentUser();
        if(response.getData() == null){
            throw new RuntimeException("Không thể lấy thông tin người dùng này");
        }
        return response.getData();
    }

    // Lấy user hiện tại
    private Long getCurrentUserId(){
        return getUserProfile().getId();
    }

    private String generateOrderNumber() {
        return "ORD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
    }

    // validate và tính order từ cart items
    private OrderCalculation calculateOrderFromCart(List<CartItem> cartItems, String voucherCode){
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        // validate products và tính tổng
        for(CartItem cartItem : cartItems){
            Product product = productRepository.findByIdAndIsDeletedFalse(cartItem.getProductId())
                    .orElseThrow(()-> new RuntimeException("Sản phẩm không tồn tại: " + cartItem.getProductId()));
            // kiểm tra trạng thái
            if(!"ACTIVE".equals(product.getStatus()))
            {
                throw new RuntimeException("Sản phẩm " + product.getName() + "không còn bán");
            }

            if(product.getStock() < cartItem.getQuantity())
            {
                throw new RuntimeException("Không đủ tồn kho cho " + product.getName());
            }

            int quantity = cartItem.getQuantity();
            BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(quantity));
            subtotal = subtotal.add(itemTotal);
            orderItems.add(OrderItem.builder()
                            .productId(product.getId())
                            .productNameAtOrder(product.getName())
                            .productPriceAtOrder(product.getPrice())
                    .quantity(quantity)
                    .build());
        }
        log.info("Subtotal: {}VND", subtotal);

        BigDecimal discount = BigDecimal.ZERO;
        Voucher voucher = null;

       if(voucherCode != null){
           voucher = applyVoucher(voucherCode, subtotal);
           discount = calculateDiscount(voucher, subtotal);
       }

       BigDecimal finalAmount = subtotal.subtract(discount);

       return  OrderCalculation.builder()
               .orderItems(orderItems)
               .subtotal(subtotal)
               .discount(discount)
               .finalAmount(finalAmount)
               .voucher(voucher)
               .build();

    }

    // áp dụng voucher
    private Voucher applyVoucher(String voucherCode, BigDecimal subtotal) {
        Voucher voucher = voucherRepository.findByCodeAndIsDeletedFalse(voucherCode)
                .orElseThrow(() -> new RuntimeException("Voucher không tồn tại"));

        // Validate voucher
        if (voucher.getQuantity() <= 0) {
            throw new RuntimeException("Voucher đã hết lượt sử dụng");
        }

        if (voucher.getExpiredAt() != null && voucher.getExpiredAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Voucher đã hết hạn");
        }

        if (subtotal.compareTo(voucher.getMinOrderValue()) < 0) {
            throw new RuntimeException(
                    String.format("Đơn hàng phải đạt tối thiểu %,d VNĐ để sử dụng voucher",
                            voucher.getMinOrderValue().longValue())
            );
        }

        log.info("Voucher [{}] hợp lệ cho đơn hàng subtotal {}",
                voucher.getCode(), subtotal);
        return voucher;
    }
    // tính số tiền giảm giá từ voucher
    private BigDecimal calculateDiscount(Voucher voucher, BigDecimal subtotal) {
        BigDecimal discount = BigDecimal.ZERO;

        if ("PERCENT".equals(voucher.getDiscountType())) {
            BigDecimal percentDecimal = voucher.getDiscountValue()
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            discount = subtotal.multiply(percentDecimal);

            // Áp dụng max discount
            if (voucher.getMaxDiscount() != null && discount.compareTo(voucher.getMaxDiscount()) > 0) {
                discount = voucher.getMaxDiscount();
            }

            log.info("Áp dụng voucher giảm {}%: -{} VNĐ", voucher.getDiscountValue(), discount);
        }
        else if ("FIXED".equals(voucher.getDiscountType())) {
            discount = voucher.getDiscountValue();
            log.info("Áp dụng voucher giảm cố định: -{} VNĐ", discount);
        }

        return discount;
    }

    // Lưu order status history
    private void saveOrderStatusHistory(Long orderId, String status, String note){
        OrderStatusHistory history = OrderStatusHistory.builder()
                .orderId(orderId)
                .status(status)
                .note(note)
                .build();
        orderStatusHistoryRepository.save(history);
    }

    /**
     * Xóa các items đã checkout khỏi giỏ hàng
     */
    private void clearSelectedCartItems(Long userId, List<CartItem> selectedItems) {
        try {
            List<Long> itemIds = selectedItems.stream()
                    .map(CartItem::getId)
                    .collect(Collectors.toList());

            cartItemRepository.deleteAllById(itemIds);
            log.info("Đã xóa {} items đã checkout khỏi giỏ hàng của user {}", itemIds.size(), userId);
        } catch (Exception e) {
            log.warn("Không thể xóa items khỏi giỏ hàng: {}", e.getMessage());
        }
    }
    // hoàn trả stock khi từ chối đặt hàng
    private void restoreProductStock (Order order){
        for(OrderItem item: order.getItems()){
            Product product = productRepository.findByIdAndIsDeletedFalse(item.getProductId()).orElse(null);
            if(product != null){
                product.setStock(product.getStock() + item.getQuantity());
                productRepository.save(product);
            }
        }
    }

    private void restoreVoucher(Order order){
        if(order.getVoucherCode() == null){
            return;
        }
        voucherRepository.findByCodeAndIsDeletedFalse(order.getVoucherCode()).ifPresent(voucher -> {
            voucher.setQuantity(voucher.getQuantity() + 1);
            voucher.setUsedCount(Math.max(0, voucher.getUsedCount() - 1));
            voucherRepository.save(voucher);
        });
    }

    // Covert Order -> OrderResponse
    private OrderResponse toOrderResponse(Order order, String trackingNumber){
        return OrderResponse.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .status(order.getStatus())
                .paymentStatus(order.getPaymentStatus())
                .paymentMethod(order.getPaymentMethod())
                .trackingNumber(trackingNumber)
                .finalAmount(order.getFinalAmount())
                .createdAt(order.getCreatedAt())
                .build();
    }

    // build detail response với status history
    private OrderDetailResponse buildOrderDetailResponse(Order order){
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> OrderItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProductId())
                        .productName(item.getProductNameAtOrder())
                        .productPrice(item.getProductPriceAtOrder())
                        .quantity(item.getQuantity())
                        .subtotal(item.getProductPriceAtOrder()
                                .multiply(BigDecimal.valueOf(item.getQuantity())))
                        .build())
                .collect(Collectors.toList());

        // Lấy status history
        List<OrderStatusHistoryResponse> historyResponses = orderStatusHistoryRepository
                .findByOrderIdOrderByCreatedAtDesc(order.getId())
                .stream()
                .map(history -> OrderStatusHistoryResponse.builder()
                        .id(history.getId())
                        .status(history.getStatus())
                        .note(history.getNote())
                        .createdAt(history.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return OrderDetailResponse.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .userId(order.getUserId())
                .userName(order.getUserName())
                .userEmail(order.getUserEmail())
                .userPhone(order.getUserPhone())
                .shippingAddress(order.getShippingAddress())
                .note(order.getNote())
                .subtotal(order.getSubtotal())
                .discountAmount(order.getDiscountAmount())
                .shippingFee(order.getShippingFee())
                .finalAmount(order.getFinalAmount())
                .voucherCode(order.getVoucherCode())
                .status(order.getStatus())
                .paymentStatus(order.getPaymentStatus())
                .paymentMethod(order.getPaymentMethod())
                .trackingNumber(null) // gọi tới shipment-service
                .items(items)
                .statusHistory(historyResponses)
                .createdAt(order.getCreatedAt())
                .confirmedAt(order.getConfirmedAt())
                .shippingAt(order.getShippingAt())
                .expectedDeliveryAt(order.getExpectedDeliveryAt())
                .deliveredAt(order.getDeliveredAt())
                .build();
    }
}
