package org.vti.dtn2504.notificationservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.vti.dtn2504.common.api.response.OrderConfirmedEvent;
import org.vti.dtn2504.notificationservice.dto.OrderPlacedEvent;
import org.vti.dtn2504.notificationservice.dto.ShipmentDeliveredEvent;
import org.vti.dtn2504.notificationservice.dto.request.SendNotificationRequest;
import org.vti.dtn2504.notificationservice.service.NotificationService;

import java.time.format.DateTimeFormatter;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderNotificationListener {

    private final NotificationService notificationService;


    /**
     * Nhận event ORDER_PLACED - Khi user đặt hàng
     */
    @RabbitListener(queues = "${queue.notification.order-placed-queue}",
    containerFactory = "rabbitListenerContainerFactory"
    )
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("Nhận ORDER_PLACED event: orderId={}", event.getOrderId());

        SendNotificationRequest request = SendNotificationRequest.builder()
                .orderId(event.getOrderId())
                .userId(event.getUserId())
                .type("ORDER_PLACED")
                .channel("EMAIL")
                .recipient(event.getUserEmail())
                .content(buildOrderPlacedContent(event))
                .build();

        notificationService.sendNotification(request);
    }

    /**
     * Nhận event ORDER_CONFIRMED - Khi admin xác nhận
     */
    @RabbitListener(queues = "${queue.notification.order-confirmed-queue}")
    public void handleOrderConfirmed(OrderConfirmedEvent event) {
        log.info("Nhận ORDER_CONFIRMED event: orderId={}", event.getOrderId());

        SendNotificationRequest request = SendNotificationRequest.builder()
                .orderId(event.getOrderId())
                .userId(event.getUserId())
                .type("ORDER_CONFIRMED")
                .channel("EMAIL")
                .recipient(event.getUserEmail())
                .content(buildOrderConfirmedContent(event))
                .build();

        notificationService.sendNotification(request);
    }

    /**
     * Nhận SHIPMENT_DELIVERED - Khi shipper xác nhận giao hàng
     */
    @RabbitListener(queues = "${queue.notification.delivery-queue}")
    public void handleShipmentDelivered(ShipmentDeliveredEvent event) {
        log.info("Nhận SHIPMENT_DELIVERED event: orderId={}", event.getOrderId());

        if (event.getCustomerEmail() == null || event.getCustomerEmail().isBlank()) {
            log.warn("Customer email null/empty, bỏ qua gửi notification");
            return;
        }

        SendNotificationRequest request = SendNotificationRequest.builder()
                .orderId(event.getOrderId())
                .userId(event.getUserId())
                .type("ORDER_DELIVERED")
                .channel("EMAIL")
                .recipient(event.getCustomerEmail())
                .content(buildOrderDeliveredContent(event))
                .build();

        notificationService.sendNotification(request);
    }

    private String buildOrderPlacedContent(OrderPlacedEvent event) {
        return String.format(
                "Chào %s,\n\n" +
                        "Đơn hàng %s của bạn đã được đặt thành công!\n" +
                        "Tổng tiền: %,.0f VNĐ\n" +
                        "Phương thức thanh toán: %s\n\n" +
                        "Đơn hàng đang chờ xác nhận từ cửa hàng.\n\n" +
                        "Cảm ơn bạn đã mua sắm tại VMall!",
                event.getUserName(),
                event.getOrderNumber(),
                event.getFinalAmount(),
                event.getPaymentMethod()
        );
    }

    private String buildOrderConfirmedContent(OrderConfirmedEvent event) {
        return String.format(
                "Chào %s,\n\n" +
                        "Đơn hàng %s của bạn đã được XÁC NHẬN!\n" +
                        "Tổng tiền: %,.0f VNĐ\n" +
                        "Địa chỉ giao hàng: %s\n\n" +
                        "Đơn hàng đang được chuẩn bị và sẽ sớm được giao đến bạn.\n" +
                        "Bạn có thể theo dõi tình trạng đơn hàng trong mục 'Đơn hàng của tôi'.\n\n" +
                        "Cảm ơn bạn đã tin tưởng VMall!",
                event.getUserName(),
                event.getOrderNumber(),
                event.getFinalAmount(),
                event.getShippingAddress()
        );
    }

    private String buildOrderDeliveredContent(ShipmentDeliveredEvent event) {
        String codInfo = event.getCodAmount().compareTo(java.math.BigDecimal.ZERO) > 0
                ? String.format("\nSố tiền COD đã thu: %,.0f VNĐ", event.getCodAmount())
                : "";

        return String.format(
                "Chào %s,\n\n" +
                        "Đơn hàng của bạn ĐÃ ĐƯỢC GIAO THÀNH CÔNG!\n\n" +
                        "Mã vận đơn: %s\n" +
                        "Shipper: %s\n" +
                        "Thời gian giao: %s%s\n\n" +
                        "Cảm ơn bạn đã mua sắm tại VMall!\n" +
                        "Hãy đánh giá trải nghiệm mua sắm của bạn nhé!",
                event.getCustomerName(),
                event.getTrackingNumber(),
                event.getShipperName(),
                event.getDeliveredAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                codInfo
        );
    }
}
