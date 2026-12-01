package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.*;

public interface PatientDocumentRepository extends JpaRepository<PatientDocument,UUID> {
    // Closed projection: document lists never fetch the binary column.
    List<Metadata> findByPatient_IdAndEliminadoFalseOrderByCreatedAtDesc(UUID patientId);
    Optional<PatientDocument> findByIdAndPatient_IdAndEliminadoFalse(UUID id,UUID patientId);
    interface Metadata {
        UUID getId(); String getFileName(); String getMediaType(); long getSizeBytes();
        DocumentCategory getCategory(); String getDescription(); Instant getCreatedAt(); String getUploadedByName();
    }
}
