package org.vti.dtn2504.mallservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlaceOrderRequest {
    private String shippingAddress;
    private String note;
    private String voucherCode;

    @NotBlank(message = "Phương thức thanh toán không được để trống")
    @Pattern(regexp = "COD|WALLET")
    private String paymentMethod;

//    private List<OrderItemRequest> items;

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod == null
                ? null
                : paymentMethod.trim().toUpperCase();
    }
}
