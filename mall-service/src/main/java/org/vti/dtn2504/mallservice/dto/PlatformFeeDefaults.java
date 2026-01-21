package org.vti.dtn2504.mallservice.dto;

import java.math.BigDecimal;

public class PlatformFeeDefaults {
    // Tỷ lệ phí mặc định: 2%
    public static final BigDecimal DEFAULT_FEE_RATE = new BigDecimal("2.00");

    // Phí tối thiểu: 1,000 VNĐ
    public static final BigDecimal DEFAULT_MIN_FEE = new BigDecimal("1000.00");

    // Phí tối đa: 500,000 VNĐ
    public static final BigDecimal DEFAULT_MAX_FEE = new BigDecimal("500000.00");

    private PlatformFeeDefaults() {}
}
