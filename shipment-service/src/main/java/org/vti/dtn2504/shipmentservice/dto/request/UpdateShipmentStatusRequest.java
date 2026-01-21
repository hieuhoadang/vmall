package org.vti.dtn2504.shipmentservice.dto.request;
import lombok.*;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateShipmentStatusRequest {
    private String status;
    private String note;
}
