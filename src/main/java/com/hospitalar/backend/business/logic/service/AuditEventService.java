package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.AuditEvent;
import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.logic.dto.AuditEventDTO;
import com.hospitalar.backend.business.logic.dto.adapter.AuditEventAdapter;
import com.hospitalar.backend.business.persistence.repository.AuditEventRepository;
import com.hospitalar.backend.security.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/** Registro de auditoría. No extiende BaseService porque los eventos son inmutables y sin baja lógica. */
@Service
@Transactional(rollbackFor = Exception.class)
public class AuditEventService {
    private final AuditEventRepository repository;
    private final AuditEventAdapter adaptador;
    private final HttpServletRequest request;

    public AuditEventService(AuditEventRepository repository, AuditEventAdapter adaptador, HttpServletRequest request) {
        this.repository = repository;
        this.adaptador = adaptador;
        this.request = request;
    }

    /** Los cambios nunca incluyen valores clínicos: sólo nombres de campos o marcas REDACTED. */
    public void registrar(UserAccount actor, String accion, String tipoEntidad, UUID entidadId, Map<String, Object> cambios) {
        repository.save(new AuditEvent(actor.getExternalSubject(), actor.getUsername(), accion, tipoEntidad, entidadId,
                "SUCCESS", correlationId(), cambios));
    }

    @Transactional(readOnly = true)
    public Page<AuditEventDTO> listar(Pageable pageable) {
        return repository.findAll(pageable).map(adaptador::toDTO);
    }

    private UUID correlationId() {
        Object valor = request.getAttribute(CorrelationIdFilter.ATTRIBUTE);
        return valor instanceof UUID id ? id : UUID.randomUUID();
    }
}
