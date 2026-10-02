package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.BedAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BedAssignmentRepository extends JpaRepository<BedAssignment, UUID> {
    Optional<BedAssignment> findByBedIdAndEndedAtIsNull(UUID bedId);
    Optional<BedAssignment> findByPatientIdAndEndedAtIsNull(UUID patientId);
    List<BedAssignment> findByBedIdOrderByStartedAtDesc(UUID bedId);
}
