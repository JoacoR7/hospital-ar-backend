package com.hospitalar.backend.business.logic.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditEventDTO {
    private UUID id;
    private Instant occurredAt;
    private String actorUsername;
    private String action;
    private String entityType;
    private UUID entityId;
    private String outcome;
    private UUID correlationId;
    private Map<String, Object> changesRedacted;
}
