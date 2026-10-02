package com.hospitalar.backend.service;

import com.hospitalar.backend.domain.AuditEvent;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.AuditEventRepository;
import com.hospitalar.backend.security.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditEventRepository events;
    private final HttpServletRequest request;
    public AuditService(AuditEventRepository events, HttpServletRequest request) { this.events = events; this.request = request; }

    public void record(UserAccount actor, String action, String type, UUID entityId, Map<String, Object> changes) {
        events.save(new AuditEvent(actor.getExternalSubject(), actor.getUsername(), action, type, entityId,
                "SUCCESS", correlationId(), changes));
    }

    public Page<AuditEvent> list(Pageable pageable) { return events.findAll(pageable); }

    private UUID correlationId() {
        Object value = request.getAttribute(CorrelationIdFilter.ATTRIBUTE);
        return value instanceof UUID id ? id : UUID.randomUUID();
    }
}
