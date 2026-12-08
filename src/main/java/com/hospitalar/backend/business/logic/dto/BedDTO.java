package com.hospitalar.backend.business.logic.dto;

import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class BedDTO extends BaseDTO {
    @NotBlank
    @Size(max = 40)
    private String visibleCode;
    @NotBlank
    @Size(max = 80)
    private String sector;
    @NotBlank
    @Size(max = 80)
    private String room;
    /** Opcional al modificar: si no se informa se conserva el estado actual. */
    private BedStatus status;
    private Integer qrVersion;
    private Instant qrRotatedAt;
}
