package org.vti.dtn2504.mallservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.mallservice.dto.request.CreateVoucherRequest;
import org.vti.dtn2504.mallservice.dto.response.VoucherResponse;
import org.vti.dtn2504.mallservice.service.VoucherService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/vouchers")
@RequiredArgsConstructor
public class VoucherController {
    private final VoucherService voucherService;

    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> getAvailableVouchers() {
        List<VoucherResponse> vouchers = voucherService.getAvailableVouchers();
        return ResponseEntity.ok(ApiResponse.success(vouchers, "Lấy danh sách voucher thành công"));
    }

    @GetMapping("/validate/{code}")
    public ResponseEntity<ApiResponse<VoucherResponse>> validateVoucher(@PathVariable String code) {
        VoucherResponse voucher = voucherService.checkVoucher(code);
        return ResponseEntity.ok(ApiResponse.success(voucher, "Kiểm tra voucher thành công"));
    }

    // ADMIN APIs
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin")
    public ResponseEntity<ApiResponse<VoucherResponse>> createVoucher(
            @Valid @RequestBody CreateVoucherRequest request
    ) {
        VoucherResponse voucher = voucherService.createVoucher(request);
        return ResponseEntity.ok(ApiResponse.success(voucher, "Tạo voucher thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/{id}")
    public ResponseEntity<ApiResponse<VoucherResponse>> updateVoucher(
            @PathVariable Long id,
            @Valid @RequestBody CreateVoucherRequest request
    ) {
        VoucherResponse voucher = voucherService.updateVoucher(id, request);
        return ResponseEntity.ok(ApiResponse.success(voucher, "Cập nhật voucher thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteVoucher(@PathVariable Long id) {
        voucherService.deleteVoucher(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa voucher thành công"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/all")
    public ResponseEntity<ApiResponse<Page<VoucherResponse>>> getAllVouchersForAdmin(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<VoucherResponse> vouchers = voucherService.getAllVouchersForAdmin(pageable);
        return ResponseEntity.ok(ApiResponse.success(vouchers, "Lấy danh sách voucher thành công"));
    }
}
