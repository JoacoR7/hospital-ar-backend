package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.BedAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BedAssignmentRepository extends JpaRepository<BedAssignment, UUID> {
    Optional<BedAssignment> findByIdAndEliminadoFalse(UUID id);
    Optional<BedAssignment> findByBedIdAndEndedAtIsNullAndEliminadoFalse(UUID bedId);
    Optional<BedAssignment> findByPatientIdAndEndedAtIsNullAndEliminadoFalse(UUID patientId);
    List<BedAssignment> findByBedIdAndEliminadoFalseOrderByStartedAtDesc(UUID bedId);
}
