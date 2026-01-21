package org.vti.dtn2504.mallservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.mallservice.dto.request.CreateVoucherRequest;
import org.vti.dtn2504.mallservice.dto.response.VoucherResponse;
import org.vti.dtn2504.mallservice.entity.Voucher;
import org.vti.dtn2504.mallservice.repository.VoucherRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class VoucherService {
    private final VoucherRepository voucherRepository;

    public VoucherResponse checkVoucher(String code)
    {
        Voucher voucher = voucherRepository.findByCodeAndIsDeletedFalse(code)
                .orElseThrow(()-> new RuntimeException("Không tìm thấy mã giảm giá"));
        boolean isCheck = isVoucherValid(voucher);
        return toVoucherResponse(voucher, isCheck);
    }

    public List<VoucherResponse> getAvailableVouchers(){
        List<Voucher> vouchers = voucherRepository.findAll();
        return vouchers.stream()
                .filter(v-> !v.getIsDeleted())
                .map(v-> toVoucherResponse(v,isVoucherValid(v)))
                .filter(VoucherResponse::getIsValid)
                .collect(Collectors.toList());
    }

    // ADMIN
    Voucher voucher;
    public VoucherResponse createVoucher(CreateVoucherRequest request) {
        // Validate discount type
        if (!request.getDiscountType().equals("FIXED") && !request.getDiscountType().equals("PERCENT")) {
            throw new RuntimeException("Loại giảm giá không hợp lệ. Chỉ chấp nhận FIXED hoặc PERCENT");
        }

        // Validate discount value
        if (request.getDiscountType().equals("PERCENT") &&
                request.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new RuntimeException("Phần trăm giảm giá không được vượt quá 100%");
        }

         voucher = Voucher.builder()
                .code(request.getCode().toUpperCase())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .minOrderValue(request.getMinOrderValue() != null ? request.getMinOrderValue() : BigDecimal.ZERO)
                .maxDiscount(request.getMaxDiscount())
                .quantity(request.getQuantity())
                .usedCount(0)
                .expiredAt(request.getExpiredAt())
                .isDeleted(false)
                .build();

        voucher = voucherRepository.save(voucher);
        log.info("Created voucher: {}", voucher.getCode());

        return toVoucherResponse(voucher, isVoucherValid(voucher));
    }

    public VoucherResponse updateVoucher(Long id, CreateVoucherRequest request) {
        voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Voucher không tồn tại"));

        if (request.getCode() != null) voucher.setCode(request.getCode().toUpperCase());
        if (request.getDiscountType() != null) voucher.setDiscountType(request.getDiscountType());
        if (request.getDiscountValue() != null) voucher.setDiscountValue(request.getDiscountValue());
        if (request.getMinOrderValue() != null) voucher.setMinOrderValue(request.getMinOrderValue());
        if (request.getMaxDiscount() != null) voucher.setMaxDiscount(request.getMaxDiscount());
        if (request.getQuantity() != null) voucher.setQuantity(request.getQuantity());
        if (request.getExpiredAt() != null) voucher.setExpiredAt(request.getExpiredAt());

        voucher = voucherRepository.save(voucher);
        log.info("Updated voucher: {}", voucher.getCode());

        return toVoucherResponse(voucher, isVoucherValid(voucher));
    }

    public void deleteVoucher(Long id) {
        Voucher voucher = voucherRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Voucher không tồn tại"));

        voucher.setIsDeleted(true);
        voucher.setDeletedAt(LocalDateTime.now());
        voucherRepository.save(voucher);

        log.info("Deleted voucher: {}", voucher.getCode());
    }

    public Page<VoucherResponse> getAllVouchersForAdmin(Pageable pageable) {
        Page<Voucher> vouchers = voucherRepository.findAll(pageable);
        return vouchers.map(v -> toVoucherResponse(v, isVoucherValid(v)));
    }

    private boolean isVoucherValid(Voucher voucher) {
        if (voucher.getIsDeleted()) return false;
        if (voucher.getQuantity() <= 0) return false;
        if (voucher.getExpiredAt() != null && voucher.getExpiredAt().isBefore(LocalDateTime.now())) return false;
        return true;
    }

    private VoucherResponse toVoucherResponse(Voucher voucher, boolean isValid) {
        return VoucherResponse.builder()
                .id(voucher.getId())
                .code(voucher.getCode())
                .discountType(voucher.getDiscountType())
                .discountValue(voucher.getDiscountValue())
                .minOrderValue(voucher.getMinOrderValue())
                .maxDiscount(voucher.getMaxDiscount())
                .quantity(voucher.getQuantity())
                .usedCount(voucher.getUsedCount())
                .expiredAt(voucher.getExpiredAt())
                .isValid(isValid)
                .build();
    }
}
