package org.vti.dtn2504.usermanager.dto.request;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAddressRequest {
    private String receiverName;
    @Pattern(regexp = "^$|\\d{10,11}")
    private String phone;
    private String addressLine;
    private boolean isDefault;
}
