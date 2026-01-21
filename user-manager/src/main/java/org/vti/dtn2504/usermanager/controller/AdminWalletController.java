package org.vti.dtn2504.usermanager.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.usermanager.dto.response.WalletTransactionResponse;
import org.vti.dtn2504.usermanager.service.WalletService;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/wallet")
public class AdminWalletController {
    private final WalletService walletService;
    private Long getAdminId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
    @GetMapping("/withdraw/pending")
    public ResponseEntity<ApiResponse<Page<WalletTransactionResponse>>> getPendingWithdrawals(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(walletService.getPendingWithdrawals(pageable)));
    }
    @PostMapping("/withdraw/{wtId}/complete")
    public ResponseEntity<ApiResponse<String>> completeWithdraw(@PathVariable Long wtId, @RequestBody Map<String, String> body, Authentication auth) {
        walletService.completeWithdraw(wtId, body.getOrDefault("note", ""), getAdminId(auth));
        return ResponseEntity.ok(ApiResponse.success("","Đã xử lý rút tiền thành công"));
    }
    @PostMapping("/withdraw/{wtId}/reject")
    public ResponseEntity<ApiResponse<String>> rejectWithdraw(@PathVariable Long wtId, @RequestBody Map<String, String> body, Authentication auth) {
        walletService.rejectWithdraw(wtId, body.getOrDefault("reason", "Không đủ điều kiện"), getAdminId(auth));
        return ResponseEntity.ok(ApiResponse.success("","Đã từ chối và hoàn tiền"));
    }
}
