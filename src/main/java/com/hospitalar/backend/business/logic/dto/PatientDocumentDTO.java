package com.hospitalar.backend.business.logic.dto;

import com.hospitalar.backend.business.domain.enumeration.DocumentCategory;

import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class PatientDocumentDTO extends BaseDTO {
    private String fileName;
    private String mediaType;
    private long sizeBytes;
    private DocumentCategory category;
    private String description;
    private Instant createdAt;
    private String uploadedByName;
}
