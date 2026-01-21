package org.vti.dtn2504.mallservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.vti.dtn2504.mallservice.dto.PlatformFeeDefaults;
import org.vti.dtn2504.mallservice.entity.Order;
import org.vti.dtn2504.mallservice.entity.PlatformFee;
import org.vti.dtn2504.mallservice.entity.PlatformFeeConfig;
import org.vti.dtn2504.mallservice.repository.PlatformFeeConfigRepository;
import org.vti.dtn2504.mallservice.repository.PlatformFeeRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlatformFeeService {
    private final PlatformFeeRepository platformFeeRepository;
    private final PlatformFeeConfigRepository platformFeeConfigRepository;

    /**
     * Lấy hoặc tạo config mặc định
     */
    public PlatformFeeConfig getActiveConfig(){
        return platformFeeConfigRepository.findTopByStatusOrderByCreatedAtDesc("ACTIVE")
                .orElseGet(this::createDefaultConfig);
    }

    @Transactional
    public PlatformFeeConfig createDefaultConfig() {
        log.warn("Không có config phí sàn ACTIVE, tạo config mặc định");

        PlatformFeeConfig defaultConfig = PlatformFeeConfig.builder()
                .feeRate(PlatformFeeDefaults.DEFAULT_FEE_RATE)
                .minFee(PlatformFeeDefaults.DEFAULT_MIN_FEE)
                .maxFee(PlatformFeeDefaults.DEFAULT_MAX_FEE)
                .status("ACTIVE")
                .build();

        PlatformFeeConfig saved = platformFeeConfigRepository.save(defaultConfig);
        log.info("Đã tạo config phí sàn mặc định: rate={}%, min={}, max={}",
                saved.getFeeRate(), saved.getMinFee(), saved.getMaxFee());

        return saved;
    }

    /**
     * Tính phí sàn cho đơn hàng
     * PHÍ SÀN = SUBTOTAL (tổng giá trị sản phẩm) * FEE_RATE / 100
     */
    public BigDecimal calculatePlatformFee(Order order, PlatformFeeConfig config) {
        if (config == null || config.getFeeRate() == null) {
            log.warn("Config hoặc feeRate null, không tính phí sàn");
            return BigDecimal.ZERO;
        }

        BigDecimal feeRate = config.getFeeRate();

        BigDecimal baseAmount = order.getSubtotal();

        if (baseAmount == null || baseAmount.compareTo(BigDecimal.ZERO) <= 0) {
            log.info("Subtotal = 0 hoặc null, không tính phí sàn");
            return BigDecimal.ZERO;
        }

        // Tính phí = baseAmount * feeRate / 100
        BigDecimal fee = baseAmount
                .multiply(feeRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        log.debug("Phí sàn ban đầu: {} = {} * {}% / 100", fee, baseAmount, feeRate);

        // Áp dụng phí tối thiểu
        if (config.getMinFee() != null && fee.compareTo(config.getMinFee()) < 0) {
            log.debug("Áp dụng phí tối thiểu: {} -> {}", fee, config.getMinFee());
            fee = config.getMinFee();
        }

        // Áp dụng phí tối đa
        if (config.getMaxFee() != null && fee.compareTo(config.getMaxFee()) > 0) {
            log.debug("Áp dụng phí tối đa: {} -> {}", fee, config.getMaxFee());
            fee = config.getMaxFee();
        }

        log.info("Phí sàn: {} VNĐ (base: {}, rate: {}%)", fee, baseAmount, feeRate);
        return fee;
    }

    /**
     * Lưu phí sàn vào database
     */
    @Transactional
    public void savePlatformFee(Order order, Long userId, BigDecimal feeAmount, PlatformFeeConfig config) {
        if (feeAmount == null || feeAmount.compareTo(BigDecimal.ZERO) <= 0) {
            log.info("Phí sàn = 0, không lưu vào database");
            return;
        }

        // Check duplicate
        if (platformFeeRepository.existsByOrderId(order.getId())) {
            log.warn("Phí sàn đã tồn tại cho order {}, skip", order.getId());
            return;
        }

        BigDecimal feeRate = config != null && config.getFeeRate() != null
                ? config.getFeeRate()
                : BigDecimal.ZERO;

        PlatformFee platformFee = PlatformFee.builder()
                .orderId(order.getId())
                .userId(userId)
                .feeRate(feeRate)
                .feeAmount(feeAmount)
                .baseAmount(order.getSubtotal())
                .description("Phí sàn cho đơn hàng " + order.getOrderNumber())
                .status("COMPLETED")
                .build();

        platformFeeRepository.save(platformFee);
        log.info("Đã lưu phí sàn: {} VNĐ cho đơn hàng {}", feeAmount, order.getOrderNumber());
    }

}
