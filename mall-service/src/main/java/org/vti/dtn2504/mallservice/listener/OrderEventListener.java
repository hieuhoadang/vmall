package org.vti.dtn2504.mallservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.mallservice.dto.ShipmentCreatedEvent;
import org.vti.dtn2504.mallservice.dto.ShipmentDeliveredEvent;
import org.vti.dtn2504.mallservice.entity.Order;
import org.vti.dtn2504.mallservice.entity.OrderStatusHistory;
import org.vti.dtn2504.mallservice.repository.OrderRepository;
import org.vti.dtn2504.mallservice.repository.OrderStatusHistoryRepository;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventListener {
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    /**
     * Nhận SHIPMENT_CREATED từ shipment-service
     * → Cập nhật shippingFee và finalAmount
     */
    @RabbitListener(queues = "${queue.shipment-created.queue}")
    public void handleShipmentCreated(ShipmentCreatedEvent event) {
        log.info("ORDER-SERVICE NHẬN SHIPMENT_CREATED: orderId = {}", event.getOrderId());

        try {
            Order order = orderRepository.findById(event.getOrderId())
                    .orElseThrow(() -> new RuntimeException("Order không tồn tại"));

            order.setShippingFee(event.getShippingFee());
            order.setExpectedDeliveryAt(event.getExpectedDeliveryAt());

            // Recalculate finalAmount = subtotal - discount + shippingFee
            BigDecimal finalAmount = order.getSubtotal()
                    .subtract(order.getDiscountAmount())
                    .add(event.getShippingFee());
            order.setFinalAmount(finalAmount);

            orderRepository.save(order);

            log.info("ĐÃ CẬP NHẬT ORDER {} - shippingFee: {}, finalAmount: {}",
                    event.getOrderId(), event.getShippingFee(), finalAmount);

        } catch (Exception e) {
            log.error("LỖI CẬP NHẬT ORDER {}: {}", event.getOrderId(), e.getMessage(), e);
            throw new RuntimeException("Failed to update order", e);
        }
    }

    /**
     * Nhận SHIPMENT_DELIVERED từ shipment-service
     * → Cập nhật order status = DELIVERED
     */
    @RabbitListener(queues = "${queue.delivery.queue}")
    @Transactional
    public void handleShipmentDelivered(ShipmentDeliveredEvent event) {
        log.info("ORDER-SERVICE NHẬN SHIPMENT_DELIVERED: orderId = {}", event.getOrderId());

        try {
            Order order = orderRepository.findById(event.getOrderId())
                    .orElseThrow(() -> new RuntimeException("Order không tồn tại"));

            // Cập nhật status = DELIVERED
            String oldStatus = order.getStatus();
            order.setStatus("DELIVERED");
            order.setDeliveredAt(event.getDeliveredAt());

            // Nếu là COD -> cập nhật payment status = PAID
            if ("COD".equals(order.getPaymentMethod()) && "UNPAID".equals(order.getPaymentStatus())) {
                order.setPaymentStatus("PAID");
                order.setPaidAt(event.getDeliveredAt());
                log.info("COD đã thanh toán cho order {}", order.getId());
            }

            orderRepository.save(order);

            // Lưu history
            saveOrderStatusHistory(
                    order.getId(),
                    "DELIVERED",
                    String.format("Đã giao hàng thành công bởi shipper: %s", event.getShipperName())
            );

            log.info("ĐÃ CẬP NHẬT ORDER {} → DELIVERED (old status: {})", event.getOrderId(), oldStatus);

        } catch (Exception e) {
            log.error("LỖI CẬP NHẬT ORDER {}: {}", event.getOrderId(), e.getMessage(), e);
            throw new RuntimeException("Failed to update order to delivered", e);
        }
    }

    private void saveOrderStatusHistory(Long orderId, String status, String note) {
        OrderStatusHistory history = OrderStatusHistory.builder()
                .orderId(orderId)
                .status(status)
                .note(note)
                .build();
        orderStatusHistoryRepository.save(history);
    }
}
