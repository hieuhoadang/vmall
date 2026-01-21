package org.vti.dtn2504.usermanager.dto.request;
import lombok.*;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryUpdateRequest {
    private BigDecimal rating;
}
