package com.hospitalar.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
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

    protected BedAssignment() {}

    public BedAssignment(Bed bed, Patient patient, UUID assignedBy) {
        this(bed, patient, assignedBy, Instant.now());
    }

    public BedAssignment(Bed bed, Patient patient, UUID assignedBy, Instant startedAt) {
        this.bed = bed;
        this.patient = patient;
        this.assignedBy = assignedBy;
        this.startedAt = startedAt;
    }

    public void end(UUID actor, String reason) {
        if (endedAt != null) throw new IllegalStateException("La asignación ya finalizó");
        endedAt = Instant.now();
        endedBy = actor;
        endReason = reason;
    }

    public Bed getBed() { return bed; }
    public Patient getPatient() { return patient; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public UUID getAssignedBy() { return assignedBy; }
    public UUID getEndedBy() { return endedBy; }
    public String getEndReason() { return endReason; }
}
