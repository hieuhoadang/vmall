package org.vti.dtn2504.usermanager.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateShipperRequest {
    private String vehicle;
    private String status; // ACTIVE, INACTIVE, BUSY
}
