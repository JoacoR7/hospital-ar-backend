package com.hospitalar.backend.business.logic.dto;

import jakarta.validation.constraints.NotNull;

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
public class CreateBedAssignmentDTO {
    @NotNull
    private UUID bedId;
    @NotNull
    private UUID patientId;
    @NotNull
    private Long bedVersion;
    @NotNull
    private Long patientVersion;
}
