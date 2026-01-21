package org.vti.dtn2504.mallservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.vti.dtn2504.mallservice.entity.PlatformFeeConfig;

import java.util.Optional;

public interface PlatformFeeConfigRepository extends JpaRepository<PlatformFeeConfig, Long> {
    /**
     * Lấy config ACTIVE mới nhất
     */
    Optional<PlatformFeeConfig> findTopByStatusOrderByCreatedAtDesc(String status);

    /**
     * Query backup
     */
    @Query("SELECT c FROM PlatformFeeConfig c WHERE c.status = :status ORDER BY c.createdAt DESC LIMIT 1")
    Optional<PlatformFeeConfig> findLatestActiveConfig(String status);
}
