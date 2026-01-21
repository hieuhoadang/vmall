package org.vti.dtn2504.usermanager.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.usermanager.entity.Shipper;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShipperRepository extends JpaRepository<Shipper, Long> {
    Optional<Shipper> findByUserId(Long userId);

    List<Shipper> findByStatus(String status);

    @Query("SELECT s FROM Shipper s WHERE s.status = 'ACTIVE' ORDER BY s.rating DESC, s.totalDelivered DESC")
    List<Shipper> findAvailableShippers();
}
