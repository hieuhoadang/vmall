package org.vti.dtn2504.usermanager.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.vti.dtn2504.usermanager.validator.ValidRole;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserByAdminRequest {
    @NotBlank
    private String username;
    @NotBlank
    @Pattern(
            regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@$!%*?&._\\-])[A-Za-z\\d@$!%*?&._\\-]{6,}$",
            message = "Mật khẩu phải có chữ hoa, chữ thường, số và ký tự đặc biệt"
    )
    private String password;
    @Email
    @NotBlank
    private String email;
    @Pattern(regexp = "^$|\\d{10,11}")
    private String phone;
    private String fullName;
    @ValidRole
    private String role;
    @JsonIgnore
    private String status = "ACTIVE";

}
