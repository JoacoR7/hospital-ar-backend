package com.hospitalar.backend.business.domain.entity;

import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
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

    public Bed(String visibleCode, String sector, String room, String qrPublicId) {
        this.visibleCode = visibleCode;
        this.sector = sector;
        this.room = room;
        this.qrPublicId = qrPublicId;
    }
}
