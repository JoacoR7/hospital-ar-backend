package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.PatientDocument;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientDocumentRepository extends BaseRepository<PatientDocument> {
    List<PatientDocumentMetadata> findByPatient_IdAndEliminadoFalseOrderByCreatedAtDesc(UUID patientId);

    Optional<PatientDocument> findByIdAndPatient_IdAndEliminadoFalse(UUID id, UUID patientId);
}
