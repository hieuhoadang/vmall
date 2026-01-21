package org.vti.dtn2504.usermanager.dto.request;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {
    private String fullName;
    @Pattern(regexp = "^$|\\d{10,11}", message = "Số điện thoại phải có 10-11 chữ số")
    private String phone;
}
