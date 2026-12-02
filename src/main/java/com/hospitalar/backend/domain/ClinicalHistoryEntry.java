package com.hospitalar.backend.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="clinical_history_entry")
public class ClinicalHistoryEntry extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="patient_id",nullable=false)
    private Patient patient;
    @Column(nullable=false,length=160) private String title;
    @Column(nullable=false,columnDefinition="text") private String body;
    @Column(nullable=false) private Instant occurredAt;
    @Column(nullable=false) private UUID authorId;
    @Column(nullable=false,length=160) private String authorName;
    @Enumerated(EnumType.STRING) @Column(nullable=false,columnDefinition="varchar(20) default 'MEDICAL'")
    private HistoryEntryType entryType=HistoryEntryType.MEDICAL;
    protected ClinicalHistoryEntry() {}
    public ClinicalHistoryEntry(Patient patient,String title,String body,Instant occurredAt,UUID authorId,String authorName,
                                HistoryEntryType entryType) {
        this.patient=patient; this.title=title; this.body=body; this.occurredAt=occurredAt;
        this.authorId=authorId; this.authorName=authorName; this.entryType=entryType;
    }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getAuthorName() { return authorName; }
    public HistoryEntryType getEntryType() { return entryType; }
}
