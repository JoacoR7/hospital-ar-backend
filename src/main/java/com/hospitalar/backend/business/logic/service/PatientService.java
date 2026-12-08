package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.logic.dto.PatientDTO;
import com.hospitalar.backend.business.logic.dto.VitalSignsDTO;
import com.hospitalar.backend.business.logic.dto.adapter.PatientAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.logic.util.ControlVersion;
import com.hospitalar.backend.business.persistence.repository.PatientRepository;
import com.hospitalar.backend.security.ClinicalAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(rollbackFor = Exception.class)
public class PatientService extends BaseService<Patient, PatientDTO> {
    private final BedAssignmentService bedAssignmentService;
    private final UserAccountService userAccountService;
    private final AuditEventService auditEventService;

    public PatientService(PatientRepository repository, PatientAdapter adaptador,
                          BedAssignmentService bedAssignmentService, UserAccountService userAccountService,
                          AuditEventService auditEventService) {
        super(repository, adaptador);
        this.bedAssignmentService = bedAssignmentService;
        this.userAccountService = userAccountService;
        this.auditEventService = auditEventService;
    }

    /** Enfermería no recibe los estudios positivos. */
    @Override
    protected PatientDTO aDTO(Patient paciente) {
        PatientDTO dto = adaptador.toDTO(paciente);
        if (!ClinicalAccess.isFull()) {
            dto.setPositiveStudies(null);
        }
        return dto;
    }

    @Override
    protected void postAlta(Patient paciente) {
        auditEventService.registrar(userAccountService.usuarioActual(), "PATIENT_CREATED", "PATIENT", paciente.getId(),
                Map.of("fields", List.of("administrative", "clinical")));
    }

    @Override
    protected void postModificacion(Patient paciente) {
        auditEventService.registrar(userAccountService.usuarioActual(), "PATIENT_UPDATED", "PATIENT", paciente.getId(),
                Map.of("fields", List.of("administrative", "clinical"), "clinicalValues", "REDACTED"));
    }

    @Override
    protected void validar(BaseUseCaseService useCase, Patient paciente) {
        if (useCase == BaseUseCaseService.BAJA && bedAssignmentService.tieneAsignacionActiva(paciente.getId())) {
            throw ErrorServiceException.conflicto("PATIENT_HAS_ACTIVE_ASSIGNMENT",
                    "Finalice la asignación antes de eliminar el paciente");
        }
    }

    @Override
    protected void postBaja(Patient paciente) {
        auditEventService.registrar(userAccountService.usuarioActual(), "PATIENT_DELETED", "PATIENT", paciente.getId(),
                Map.of("clinicalValues", "REDACTED"));
    }

    /** Disponible también para enfermería: sólo cambia los signos vitales informados. */
    public PatientDTO actualizarSignosVitales(UUID id, VitalSignsDTO dto) {
        Patient paciente = obtenerEntidad(id);
        ControlVersion.verificar(paciente.getVersion(), dto.getVersion());
        Map<String, String> signos = new LinkedHashMap<>(paciente.getVitalSigns());
        Map<String, String> informados = new LinkedHashMap<>();
        informados.put("heartRate", dto.getHeartRate());
        informados.put("bloodPressure", dto.getBloodPressure());
        informados.put("temperature", dto.getTemperature());
        informados.put("oxygenSaturation", dto.getOxygenSaturation());
        informados.put("respiratoryRate", dto.getRespiratoryRate());
        for (Map.Entry<String, String> signo : informados.entrySet()) {
            if (signo.getValue() == null) continue;
            if (signo.getValue().isBlank()) signos.remove(signo.getKey());
            else signos.put(signo.getKey(), signo.getValue().trim());
        }
        paciente.setVitalSigns(Map.copyOf(signos));
        Patient guardado = repository.saveAndFlush(paciente);
        auditEventService.registrar(userAccountService.usuarioActual(), "VITAL_SIGNS_UPDATED", "PATIENT", id,
                Map.of("fields", List.of("vitalSigns"), "clinicalValues", "REDACTED"));
        return aDTO(guardado);
    }

    @Override
    protected String mensajeNoEncontrada() {
        return "Paciente no encontrado";
    }
}
