package org.vti.dtn2504.usermanager.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.vti.dtn2504.usermanager.entity.UserAddress;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private Long id;
    private String username;
    private String email;
    private String phone;
    private String fullName;
    private String role;
    private String status;
    private List<UserAddress> addresses;
}
