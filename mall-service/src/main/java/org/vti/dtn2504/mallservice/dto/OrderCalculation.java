package org.vti.dtn2504.mallservice.dto;

import lombok.Builder;
import lombok.Data;
import org.vti.dtn2504.mallservice.entity.OrderItem;
import org.vti.dtn2504.mallservice.entity.Voucher;

import java.math.BigDecimal;
import java.util.List;

@Builder
@Data
public class OrderCalculation {
    private List<OrderItem> orderItems;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal shippingFee;
    private BigDecimal finalAmount;
    private Voucher voucher;
}
