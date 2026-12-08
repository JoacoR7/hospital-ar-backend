package com.hospitalar.backend.business.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Registro de auditoría: inmutable y sin baja lógica, por eso no extiende BaseEntity. */
@Entity
@Getter
@Immutable
@NoArgsConstructor
@Table(name = "audit_event")
public class AuditEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, updatable = false)
    private Instant occurredAt;
    @Column(nullable = false, updatable = false, length = 160)
    private String actorSubject;
    @Column(nullable = false, updatable = false, length = 120)
    private String actorUsername;
    @Column(nullable = false, updatable = false, length = 80)
    private String action;
    @Column(nullable = false, updatable = false, length = 80)
    private String entityType;
    @Column(updatable = false)
    private UUID entityId;
    @Column(nullable = false, updatable = false, length = 30)
    private String outcome;
    @Column(nullable = false, updatable = false)
    private UUID correlationId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private Map<String, Object> changesRedacted;

    public AuditEvent(String actorSubject, String actorUsername, String action, String entityType,
                      UUID entityId, String outcome, UUID correlationId, Map<String, Object> changesRedacted) {
        this.occurredAt = Instant.now();
        this.actorSubject = actorSubject;
        this.actorUsername = actorUsername;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.outcome = outcome;
        this.correlationId = correlationId;
        this.changesRedacted = Map.copyOf(changesRedacted);
    }
}
