package com.hospitalar.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "bed")
public class Bed extends BaseEntity {
    @Column(nullable = false, unique = true, length = 40)
    private String visibleCode;
    @Column(nullable = false, length = 80)
    private String sector;
    @Column(nullable = false, length = 80)
    private String room;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BedStatus status = BedStatus.AVAILABLE;
    @Column(nullable = false, unique = true, length = 64)
    private String qrPublicId;
    @Column(nullable = false)
    private int qrVersion = 1;
    @Column(nullable = false)
    private Instant qrRotatedAt = Instant.now();

    protected Bed() {}

    public Bed(String visibleCode, String sector, String room, String qrPublicId) {
        this.visibleCode = visibleCode;
        this.sector = sector;
        this.room = room;
        this.qrPublicId = qrPublicId;
    }

    public void update(String visibleCode, String sector, String room, BedStatus status) {
        this.visibleCode = visibleCode;
        this.sector = sector;
        this.room = room;
        this.status = status;
    }

    public void markOccupied() { status = BedStatus.OCCUPIED; }
    public void markAvailable() { status = BedStatus.AVAILABLE; }
    public void rotateQr(String value) { qrPublicId = value; qrVersion++; qrRotatedAt = Instant.now(); }
    public String getVisibleCode() { return visibleCode; }
    public String getSector() { return sector; }
    public String getRoom() { return room; }
    public BedStatus getStatus() { return status; }
    public String getQrPublicId() { return qrPublicId; }
    public int getQrVersion() { return qrVersion; }
    public Instant getQrRotatedAt() { return qrRotatedAt; }
}
