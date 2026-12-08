package com.hospitalar.backend.business.logic.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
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
public class ScanPatientDTO {
    private String displayName;
    private int age;
    private String sex;
    private String admissionReason;
    private List<String> baseConditions;
    private Map<String, String> vitalSigns;
    private List<String> dailyEvolution;
    private List<String> currentTreatment;
    private List<String> indications;
    private List<String> positiveStudies;
    private Instant clinicalUpdatedAt;
    private UUID patientId;
}
