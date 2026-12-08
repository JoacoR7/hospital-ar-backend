package com.hospitalar.backend.business.logic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class PatientDTO extends BaseDTO {
    @NotBlank
    @Size(max = 40)
    private String fictionalDocument;
    @NotBlank
    @Size(max = 100)
    private String givenName;
    @NotBlank
    @Size(max = 100)
    private String familyName;
    @NotNull
    @Past
    private LocalDate birthDate;
    @NotBlank
    @Size(max = 30)
    private String sex;
    private boolean active;
    @NotBlank
    @Size(max = 2000)
    private String admissionReason;
    private List<@NotBlank String> baseConditions;
    private Map<String, String> vitalSigns;
    private List<@NotBlank String> dailyEvolution;
    private List<@NotBlank String> currentTreatment;
    private List<@NotBlank String> indications;
    /** Sólo para el equipo médico: para enfermería queda en null y no se serializa. */
    private List<@NotBlank String> positiveStudies;
}
