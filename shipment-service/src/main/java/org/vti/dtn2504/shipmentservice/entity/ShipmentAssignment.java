package org.vti.dtn2504.shipmentservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "shipment_assignments")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShipmentAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false)
    private Long shipmentId;

    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;

    @Column(name = "assigned_by")
    private String assignedBy; // ADMIN hoặc SELF_PICKUP

    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "ASSIGNED"; // ASSIGNED, ACCEPTED, PICKED_UP, COMPLETED, FAILED

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @PrePersist
    protected void onCreate() {
        if (assignedAt == null) {
            assignedAt = LocalDateTime.now();
        }
    }
}
