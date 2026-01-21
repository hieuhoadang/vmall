package org.vti.dtn2504.mallservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.vti.dtn2504.mallservice.entity.PlatformFee;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

public interface PlatformFeeRepository extends JpaRepository<PlatformFee, Long> {
    /**
     * Kiểm tra đã có phí sàn cho order
     */
    boolean existsByOrderId(Long orderId);

}
