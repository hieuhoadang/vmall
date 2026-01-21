package org.vti.dtn2504.usermanager.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.usermanager.dto.request.AdminBankAccountRequest;
import org.vti.dtn2504.usermanager.dto.response.AdminBankAccountResponse;
import org.vti.dtn2504.usermanager.service.AdminBankAccountService;

@RestController
@RequestMapping("/api/v1/admin/bank-accounts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminBankAccountController {
    private final AdminBankAccountService adminBankAccountService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminBankAccountResponse>>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<AdminBankAccountResponse> result = adminBankAccountService.getAllBankAccounts(search, page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminBankAccountResponse>> create(
            @Valid @RequestBody AdminBankAccountRequest req) {
        AdminBankAccountResponse res = adminBankAccountService.createBankAccount(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(res, "Thêm tài khoản ngân hàng thành công"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminBankAccountResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody AdminBankAccountRequest req) {
        AdminBankAccountResponse res = adminBankAccountService.updateBankAccount(id, req);
        return ResponseEntity.ok(ApiResponse.success(res, "Cập nhật thành công"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<String>> delete(@PathVariable Long id) {
        adminBankAccountService.deleteBankAccount(id);
        return ResponseEntity.ok(ApiResponse.success("Xóa tài khoản ngân hàng thành công"));
    }
}
