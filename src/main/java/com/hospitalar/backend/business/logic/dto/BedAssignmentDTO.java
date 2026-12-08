package com.hospitalar.backend.business.logic.dto;

import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class BedAssignmentDTO extends BaseDTO {
    private UUID bedId;
    private UUID patientId;
    private Instant startedAt;
    private Instant endedAt;
    private UUID assignedBy;
    private UUID endedBy;
    private String endReason;
}
