package org.vti.dtn2504.shipmentservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.vti.dtn2504.shipmentservice.entity.ShipmentAssignment;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShipmentAssignmentRepository extends JpaRepository<ShipmentAssignment, Long> {
    Optional<ShipmentAssignment> findByShipmentId(Long shipmentId);
    List<ShipmentAssignment> findByShipperId(Long shipperId);
    boolean existsByShipmentId(Long shipmentId);
}
