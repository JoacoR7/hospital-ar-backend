package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.ClinicalHistoryEntry;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ClinicalHistoryEntryRepository extends BaseRepository<ClinicalHistoryEntry> {
    List<ClinicalHistoryEntry> findByPatient_IdAndEliminadoFalseOrderByOccurredAtDescCreatedAtDesc(UUID patientId);
}
