package com.hospitalar.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Immutable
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

    protected AuditEvent() {}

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

    public UUID getId() { return id; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getActorSubject() { return actorSubject; }
    public String getActorUsername() { return actorUsername; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public UUID getEntityId() { return entityId; }
    public String getOutcome() { return outcome; }
    public UUID getCorrelationId() { return correlationId; }
    public Map<String, Object> getChangesRedacted() { return changesRedacted; }
}
