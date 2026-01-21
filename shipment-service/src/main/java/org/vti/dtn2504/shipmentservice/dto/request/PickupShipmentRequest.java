package org.vti.dtn2504.shipmentservice.dto.request;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PickupShipmentRequest {
    @NotNull(message = "Shipment ID không được để trống")
    private Long shipmentId;

    private String note;
}
