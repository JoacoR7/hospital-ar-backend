package com.hospitalar.backend.web;

import com.hospitalar.backend.domain.DocumentCategory;
import com.hospitalar.backend.domain.HistoryEntryType;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;

public final class PatientRecordModels {
    private PatientRecordModels() {}
    public record Document(UUID id,String fileName,String mediaType,long sizeBytes,DocumentCategory category,
                           String description,Instant createdAt,String uploadedByName) {}
    public record HistoryRequest(@NotBlank @Size(max=160) String title,
                                 @NotBlank @Size(max=20000) String body, @PastOrPresent Instant occurredAt) {}
    public record HistoryEntry(UUID id,String title,String body,Instant occurredAt,String authorName,Instant createdAt,
                               HistoryEntryType entryType) {}
    public record Record(UUID patientId,String displayName,String fictionalDocument,String birthDate,String sex,
                         String admissionReason,List<String> baseConditions,Map<String,String> vitalSigns,
                         List<String> dailyEvolution,List<String> currentTreatment,List<String> indications,
                         List<String> positiveStudies,Instant clinicalUpdatedAt,List<HistoryEntry> entries,List<Document> documents,
                         long version) {}
    public record Content(String fileName,String mediaType,byte[] bytes) {}
}
