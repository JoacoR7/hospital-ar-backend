package com.hospitalar.backend.business.logic.dto;

import java.time.LocalDate;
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
public class PatientAdminDTO {
    private UUID patientId;
    private String fictionalDocument;
    private LocalDate birthDate;
    private boolean active;
    private long version;
}
