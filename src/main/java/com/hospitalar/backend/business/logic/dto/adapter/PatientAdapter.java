package com.hospitalar.backend.business.logic.dto.adapter;

import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.logic.dto.ClinicalHistoryEntryDTO;
import com.hospitalar.backend.business.logic.dto.PatientAdminDTO;
import com.hospitalar.backend.business.logic.dto.PatientDTO;
import com.hospitalar.backend.business.logic.dto.PatientDocumentDTO;
import com.hospitalar.backend.business.logic.dto.PatientRecordDTO;
import com.hospitalar.backend.business.logic.dto.ScanPatientDTO;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Map;

@Component
public class PatientAdapter extends BaseAdapter<Patient, PatientDTO> {
    @Override
    public Patient toEntity(PatientDTO dto) {
        if (dto == null) return null;
        Patient paciente = new Patient();
        actualizarEntidad(paciente, dto);
        return paciente;
    }

    @Override
    public PatientDTO toDTO(Patient entidad) {
        if (entidad == null) return null;
        return PatientDTO.builder().id(entidad.getId()).version(entidad.getVersion())
                .fictionalDocument(entidad.getFictionalDocument()).givenName(entidad.getGivenName())
                .familyName(entidad.getFamilyName()).birthDate(entidad.getBirthDate()).sex(entidad.getSex())
                .active(entidad.isActive()).admissionReason(entidad.getAdmissionReason())
                .baseConditions(entidad.getBaseConditions()).vitalSigns(entidad.getVitalSigns())
                .dailyEvolution(entidad.getDailyEvolution()).currentTreatment(entidad.getCurrentTreatment())
                .indications(entidad.getIndications()).positiveStudies(entidad.getPositiveStudies())
                .build();
    }

    /** Las listas y signos vitales omitidos quedan vacíos. */
    @Override
    public void actualizarEntidad(Patient paciente, PatientDTO dto) {
        paciente.setFictionalDocument(dto.getFictionalDocument());
        paciente.setGivenName(dto.getGivenName());
        paciente.setFamilyName(dto.getFamilyName());
        paciente.setBirthDate(dto.getBirthDate());
        paciente.setSex(dto.getSex());
        paciente.setAdmissionReason(dto.getAdmissionReason());
        paciente.setBaseConditions(dto.getBaseConditions() == null ? List.of() : List.copyOf(dto.getBaseConditions()));
        paciente.setVitalSigns(dto.getVitalSigns() == null ? Map.of() : Map.copyOf(dto.getVitalSigns()));
        paciente.setDailyEvolution(dto.getDailyEvolution() == null ? List.of() : List.copyOf(dto.getDailyEvolution()));
        paciente.setCurrentTreatment(dto.getCurrentTreatment() == null ? List.of() : List.copyOf(dto.getCurrentTreatment()));
        paciente.setIndications(dto.getIndications() == null ? List.of() : List.copyOf(dto.getIndications()));
        paciente.setPositiveStudies(dto.getPositiveStudies() == null ? List.of() : List.copyOf(dto.getPositiveStudies()));
    }

    public ScanPatientDTO toScanDTO(Patient paciente) {
        return ScanPatientDTO.builder().patientId(paciente.getId())
                .displayName(paciente.getGivenName() + " " + paciente.getFamilyName())
                .age(Period.between(paciente.getBirthDate(), LocalDate.now()).getYears()).sex(paciente.getSex())
                .admissionReason(paciente.getAdmissionReason()).baseConditions(paciente.getBaseConditions())
                .vitalSigns(paciente.getVitalSigns()).dailyEvolution(paciente.getDailyEvolution())
                .currentTreatment(paciente.getCurrentTreatment()).indications(paciente.getIndications())
                .positiveStudies(paciente.getPositiveStudies()).clinicalUpdatedAt(paciente.getUpdatedAt())
                .build();
    }

    public PatientAdminDTO toAdminDTO(Patient paciente) {
        return PatientAdminDTO.builder().patientId(paciente.getId()).fictionalDocument(paciente.getFictionalDocument())
                .birthDate(paciente.getBirthDate()).active(paciente.isActive()).version(paciente.getVersion()).build();
    }

    public PatientRecordDTO toRecordDTO(Patient paciente, List<ClinicalHistoryEntryDTO> entradas,
                                        List<PatientDocumentDTO> documentos) {
        return PatientRecordDTO.builder().patientId(paciente.getId())
                .displayName(paciente.getGivenName() + " " + paciente.getFamilyName())
                .fictionalDocument(paciente.getFictionalDocument()).birthDate(paciente.getBirthDate().toString())
                .sex(paciente.getSex()).admissionReason(paciente.getAdmissionReason())
                .baseConditions(paciente.getBaseConditions()).vitalSigns(paciente.getVitalSigns())
                .dailyEvolution(paciente.getDailyEvolution()).currentTreatment(paciente.getCurrentTreatment())
                .indications(paciente.getIndications()).positiveStudies(paciente.getPositiveStudies())
                .clinicalUpdatedAt(paciente.getUpdatedAt()).entries(entradas).documents(documentos)
                .version(paciente.getVersion()).build();
    }
}
