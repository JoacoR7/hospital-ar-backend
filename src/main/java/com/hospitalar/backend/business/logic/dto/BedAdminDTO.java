package com.hospitalar.backend.business.logic.dto;

import java.time.Instant;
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
public class BedAdminDTO {
    private UUID bedId;
    private long version;
    private int qrVersion;
    private Instant qrRotatedAt;
}
