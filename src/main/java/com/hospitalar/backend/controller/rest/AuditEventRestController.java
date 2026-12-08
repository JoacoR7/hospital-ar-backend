package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.logic.dto.AuditEventDTO;
import com.hospitalar.backend.business.logic.service.AuditEventService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-events")
public class AuditEventRestController {
    private final AuditEventService auditEventService;

    public AuditEventRestController(AuditEventService auditEventService) {
        this.auditEventService = auditEventService;
    }

    @GetMapping
    public ResponseEntity<Page<AuditEventDTO>> listar(Pageable pageable) {
        return ResponseEntity.ok(auditEventService.listar(pageable));
    }
}
