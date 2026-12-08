package com.hospitalar.backend.business.logic.dto.adapter;

import com.hospitalar.backend.business.domain.entity.PatientDocument;
import com.hospitalar.backend.business.logic.dto.PatientDocumentDTO;
import com.hospitalar.backend.business.persistence.repository.PatientDocumentMetadata;
import org.springframework.stereotype.Component;

@Component
public class PatientDocumentAdapter extends BaseAdapter<PatientDocument, PatientDocumentDTO> {
    /** Los documentos se crean a partir del archivo subido, en PatientDocumentService. */
    @Override
    public PatientDocument toEntity(PatientDocumentDTO dto) {
        throw new UnsupportedOperationException("Los documentos se crean a partir del archivo subido");
    }

    @Override
    public PatientDocumentDTO toDTO(PatientDocument entidad) {
        if (entidad == null) return null;
        return PatientDocumentDTO.builder().id(entidad.getId()).version(entidad.getVersion())
                .fileName(entidad.getFileName()).mediaType(entidad.getMediaType()).sizeBytes(entidad.getSizeBytes())
                .category(entidad.getCategory()).description(entidad.getDescription())
                .createdAt(entidad.getCreatedAt()).uploadedByName(entidad.getUploadedByName()).build();
    }

    public PatientDocumentDTO toDTO(PatientDocumentMetadata metadatos) {
        return PatientDocumentDTO.builder().id(metadatos.getId()).version(metadatos.getVersion())
                .fileName(metadatos.getFileName()).mediaType(metadatos.getMediaType())
                .sizeBytes(metadatos.getSizeBytes()).category(metadatos.getCategory())
                .description(metadatos.getDescription()).createdAt(metadatos.getCreatedAt())
                .uploadedByName(metadatos.getUploadedByName()).build();
    }
}
