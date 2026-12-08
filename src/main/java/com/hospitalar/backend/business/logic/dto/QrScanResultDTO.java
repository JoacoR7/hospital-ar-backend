package com.hospitalar.backend.business.logic.dto;

import java.time.Instant;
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
public class QrScanResultDTO {
    private String outcome;
    private Instant scannedAt;
    private ScanBedDTO bed;
    private ScanPatientDTO patient;
    /** Los datos administrativos sólo se informan a ROOT. */
    private BedAdminDTO bedAdmin;
    private PatientAdminDTO patientAdmin;
    private AssignmentAdminDTO assignmentAdmin;
}
