package com.hospitalar.backend.business.logic.dto.adapter;

import com.hospitalar.backend.business.domain.entity.ClinicalHistoryEntry;
import com.hospitalar.backend.business.logic.dto.ClinicalHistoryEntryDTO;
import org.springframework.stereotype.Component;

@Component
public class ClinicalHistoryEntryAdapter extends BaseAdapter<ClinicalHistoryEntry, ClinicalHistoryEntryDTO> {
    /** Paciente, autor y tipo de entrada los completa ClinicalHistoryEntryService. */
    @Override
    public ClinicalHistoryEntry toEntity(ClinicalHistoryEntryDTO dto) {
        if (dto == null) return null;
        ClinicalHistoryEntry entrada = new ClinicalHistoryEntry();
        entrada.setTitle(dto.getTitle().trim());
        entrada.setBody(dto.getBody().trim());
        entrada.setOccurredAt(dto.getOccurredAt());
        return entrada;
    }

    @Override
    public ClinicalHistoryEntryDTO toDTO(ClinicalHistoryEntry entidad) {
        if (entidad == null) return null;
        return ClinicalHistoryEntryDTO.builder().id(entidad.getId()).version(entidad.getVersion())
                .title(entidad.getTitle()).body(entidad.getBody()).occurredAt(entidad.getOccurredAt())
                .authorName(entidad.getAuthorName()).createdAt(entidad.getCreatedAt())
                .entryType(entidad.getEntryType()).build();
    }
}
