package org.vti.dtn2504.shipmentservice.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import org.vti.dtn2504.common.api.response.OrderConfirmedEvent;
import org.vti.dtn2504.shipmentservice.dto.request.ShipmentRequest;
import org.vti.dtn2504.shipmentservice.dto.response.ShipmentResponse;
import org.vti.dtn2504.shipmentservice.service.ShipmentService;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class ShipmentEventListener {
    private final ShipmentService shipmentService;
    @RabbitListener(queues = "${queue.shipment.queue}",
    containerFactory = "rabbitListenerContainerFactory"
    )
    public void handleOrderConfirmed(OrderConfirmedEvent event) {
        log.info("SHIPMENT-SERVICE NHẬN ĐƯỢC ORDER_PLACED: orderId = {}", event.getOrderId());

        if (shipmentService.existsByOrderId(event.getOrderId())) {
            log.warn("Shipment đã tồn tại cho order {}, bỏ qua", event.getOrderId());
            return;
        }


        ShipmentRequest request = ShipmentRequest.builder()
                .orderId(event.getOrderId())
                .customerName(event.getUserName())
                .customerPhone(event.getUserPhone())
                .shippingAddress(event.getShippingAddress())
                .codAmount(event.getCodAmount())
                .weightGrams(500)
                .build();

        ShipmentResponse shipment = shipmentService.createShipment(request);
        log.info("ĐÃ TẠO SHIPMENT {} CHO ORDER {}", shipment.getTrackingNumber(), event.getOrderId());
    }
}
