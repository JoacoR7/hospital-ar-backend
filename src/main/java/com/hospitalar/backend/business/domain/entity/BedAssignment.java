package com.hospitalar.backend.business.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "bed_assignment")
public class BedAssignment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bed_id", nullable = false)
    private Bed bed;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;
    @Column(nullable = false)
    private Instant startedAt;
    private Instant endedAt;
    @Column(nullable = false)
    private UUID assignedBy;
    private UUID endedBy;
    @Column(length = 500)
    private String endReason;

    public BedAssignment(Bed bed, Patient patient, UUID assignedBy, Instant startedAt) {
        this.bed = bed;
        this.patient = patient;
        this.assignedBy = assignedBy;
        this.startedAt = startedAt;
    }
}
