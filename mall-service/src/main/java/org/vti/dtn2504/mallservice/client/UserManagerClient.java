package org.vti.dtn2504.mallservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.config.UserManagerClientConfig;
import org.vti.dtn2504.mallservice.dto.request.WalletPaymentRequest;
import org.vti.dtn2504.mallservice.dto.response.UserProfileResponse;
import org.vti.dtn2504.mallservice.dto.response.WalletPaymentResponse;

@FeignClient(
        name = "user-manager",
        configuration = UserManagerClientConfig.class
)
public interface UserManagerClient {
    @GetMapping("/api/v1/users/me")
    ApiResponse<UserProfileResponse> getCurrentUser();

    @PostMapping("/api/v1/wallet/pay")
    ApiResponse<WalletPaymentResponse> payOrder(@RequestBody WalletPaymentRequest request);
}

