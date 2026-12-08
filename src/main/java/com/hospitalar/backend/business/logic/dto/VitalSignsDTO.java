package com.hospitalar.backend.business.logic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Un valor nulo conserva el registrado; uno vacío lo quita. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VitalSignsDTO {
    @Size(max = 40)
    private String heartRate;
    @Size(max = 40)
    private String bloodPressure;
    @Size(max = 40)
    private String temperature;
    @Size(max = 40)
    private String oxygenSaturation;
    @Size(max = 40)
    private String respiratoryRate;
    @NotNull
    private Long version;
}
