package com.hospitalar.backend.business.logic.dto.adapter;

import com.hospitalar.backend.business.domain.entity.AuditEvent;
import com.hospitalar.backend.business.logic.dto.AuditEventDTO;
import org.springframework.stereotype.Component;

@Component
public class AuditEventAdapter extends BaseAdapter<AuditEvent, AuditEventDTO> {
    /** Los eventos sólo los genera AuditEventService a partir del usuario autenticado. */
    @Override
    public AuditEvent toEntity(AuditEventDTO dto) {
        throw new UnsupportedOperationException("Los eventos de auditoría no se crean desde un DTO");
    }

    @Override
    public AuditEventDTO toDTO(AuditEvent entidad) {
        if (entidad == null) return null;
        return AuditEventDTO.builder().id(entidad.getId()).occurredAt(entidad.getOccurredAt())
                .actorUsername(entidad.getActorUsername()).action(entidad.getAction())
                .entityType(entidad.getEntityType()).entityId(entidad.getEntityId()).outcome(entidad.getOutcome())
                .correlationId(entidad.getCorrelationId()).changesRedacted(entidad.getChangesRedacted()).build();
    }
}
