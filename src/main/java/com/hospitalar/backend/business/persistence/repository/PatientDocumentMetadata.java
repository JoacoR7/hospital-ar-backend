package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.enumeration.DocumentCategory;

import java.time.Instant;
import java.util.UUID;

/** Proyección cerrada de PatientDocument: los listados nunca traen la columna binaria. */
public interface PatientDocumentMetadata {
    UUID getId();

    long getVersion();

    String getFileName();

    String getMediaType();

    long getSizeBytes();

    DocumentCategory getCategory();

    String getDescription();

    Instant getCreatedAt();

    String getUploadedByName();
}
