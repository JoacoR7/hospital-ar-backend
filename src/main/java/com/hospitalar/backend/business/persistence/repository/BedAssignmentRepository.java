package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.BedAssignment;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BedAssignmentRepository extends BaseRepository<BedAssignment> {
    Optional<BedAssignment> findByBedIdAndEndedAtIsNullAndEliminadoFalse(UUID bedId);

    boolean existsByPatientIdAndEndedAtIsNullAndEliminadoFalse(UUID patientId);

    List<BedAssignment> findByBedIdAndEliminadoFalseOrderByStartedAtDesc(UUID bedId);
}
