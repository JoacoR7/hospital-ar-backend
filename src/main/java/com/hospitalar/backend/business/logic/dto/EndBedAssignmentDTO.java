package com.hospitalar.backend.business.logic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class EndBedAssignmentDTO {
    @Size(max = 500)
    private String reason;
    @NotNull
    private Long assignmentVersion;
}
