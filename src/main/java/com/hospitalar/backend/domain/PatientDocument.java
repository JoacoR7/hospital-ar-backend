package com.hospitalar.backend.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

@Entity
@Table(name="patient_document")
public class PatientDocument extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="patient_id",nullable=false)
    private Patient patient;
    @Column(nullable=false,length=180) private String fileName;
    @Column(nullable=false,length=100) private String mediaType;
    @Column(nullable=false) private long sizeBytes;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private DocumentCategory category;
    @Column(nullable=false,length=1000) private String description;
    @Column(nullable=false) private UUID uploadedBy;
    @Column(nullable=false,length=160) private String uploadedByName;
    @JdbcTypeCode(SqlTypes.LONGVARBINARY) @Column(nullable=false,columnDefinition="bytea")
    private byte[] content;
    protected PatientDocument() {}
    public PatientDocument(Patient patient,String fileName,String mediaType,DocumentCategory category,
                           String description,UUID uploadedBy,String uploadedByName,byte[] content) {
        this.patient=patient; this.fileName=fileName; this.mediaType=mediaType; this.category=category;
        this.description=description; this.uploadedBy=uploadedBy; this.uploadedByName=uploadedByName;
        this.content=content.clone(); this.sizeBytes=content.length;
    }
    public String getFileName() { return fileName; }
    public String getMediaType() { return mediaType; }
    public DocumentCategory getCategory() { return category; }
    public byte[] getContent() { return content.clone(); }
}
