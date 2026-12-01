package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.ClinicalHistoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ClinicalHistoryRepository extends JpaRepository<ClinicalHistoryEntry,UUID> {
    List<ClinicalHistoryEntry> findByPatient_IdAndEliminadoFalseOrderByOccurredAtDescCreatedAtDesc(UUID patientId);
}
