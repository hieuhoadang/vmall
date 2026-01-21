package org.vti.dtn2504.usermanager.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.usermanager.dto.request.WalletDepositRequest;
import org.vti.dtn2504.usermanager.dto.request.WalletPaymentRequest;
import org.vti.dtn2504.usermanager.dto.request.WalletWithdrawRequest;
import org.vti.dtn2504.usermanager.dto.response.UserBankAccountResponse;
import org.vti.dtn2504.usermanager.dto.response.WalletPaymentResponse;
import org.vti.dtn2504.usermanager.dto.response.WalletResponse;
import org.vti.dtn2504.usermanager.dto.response.WalletTransactionResponse;
import org.vti.dtn2504.usermanager.service.CurrentUserService;
import org.vti.dtn2504.usermanager.service.WalletService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
public class WalletController {
    private final WalletService walletService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<ApiResponse<WalletResponse>> getBalance(Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        return ResponseEntity.ok(ApiResponse.success(walletService.getBalance(userId)));
    }
    @PostMapping("/deposit")
    public ResponseEntity<ApiResponse<WalletResponse>> deposit(@Valid @RequestBody WalletDepositRequest request, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        return ResponseEntity.ok(ApiResponse.success(walletService.deposit(userId, request), "Nạp tiền thành công"));
    }
    @PostMapping("/withdraw")
    public ResponseEntity<ApiResponse<WalletResponse>> withdraw(@Valid @RequestBody WalletWithdrawRequest request, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        return ResponseEntity.ok(ApiResponse.success(walletService.withdraw(userId, request)));
    }
    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<Page<WalletTransactionResponse>>> getTransactions(Authentication authentication, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success(walletService.getMyTransactions(userId, pageable)));
    }
    @GetMapping("/bank-account")
    public ResponseEntity<ApiResponse<List<UserBankAccountResponse>>> getBankAccounts (Authentication authentication){
        Long userId = currentUserService.getCurrentUserId(authentication);
        return ResponseEntity.ok(ApiResponse.success(walletService.getMyBankAccounts(userId)));
    }

    @PostMapping("/pay")
    public ResponseEntity<ApiResponse<WalletPaymentResponse>> payOrder(@RequestBody WalletPaymentRequest request, Authentication authentication) {
        Long userId = currentUserService.getCurrentUserId(authentication);
        WalletPaymentResponse response = walletService.payOrder(userId,
                request.getOrderId(),
                request.getAmount()
                );
        return ResponseEntity.ok(ApiResponse.success(response, "Thanh toán bằng ví điện tử thành công"));
    }
}
