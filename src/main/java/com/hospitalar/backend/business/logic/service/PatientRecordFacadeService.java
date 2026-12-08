package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.domain.enumeration.DocumentCategory;
import com.hospitalar.backend.business.logic.dto.ClinicalHistoryEntryDTO;
import com.hospitalar.backend.business.logic.dto.DocumentContentDTO;
import com.hospitalar.backend.business.logic.dto.PatientDocumentDTO;
import com.hospitalar.backend.business.logic.dto.PatientRecordDTO;
import com.hospitalar.backend.business.logic.dto.adapter.PatientAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.security.ClinicalAccess;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ficha clínica del paciente: coordina paciente, historia clínica y adjuntos. Rechaza las operaciones sobre
 * pacientes inexistentes o eliminados antes de delegar en el servicio de cada entidad.
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class PatientRecordFacadeService {
    private final PatientService patientService;
    private final ClinicalHistoryEntryService clinicalHistoryEntryService;
    private final PatientDocumentService patientDocumentService;
    private final UserAccountService userAccountService;
    private final AuditEventService auditEventService;
    private final PatientAdapter patientAdapter;

    public PatientRecordFacadeService(PatientService patientService, ClinicalHistoryEntryService clinicalHistoryEntryService,
                                      PatientDocumentService patientDocumentService, UserAccountService userAccountService,
                                      AuditEventService auditEventService, PatientAdapter patientAdapter) {
        this.patientService = patientService;
        this.clinicalHistoryEntryService = clinicalHistoryEntryService;
        this.patientDocumentService = patientDocumentService;
        this.userAccountService = userAccountService;
        this.auditEventService = auditEventService;
        this.patientAdapter = patientAdapter;
    }

    public PatientRecordDTO registro(UUID patientId) {
        Patient paciente = obtenerPaciente(patientId);
        PatientRecordDTO registro = patientAdapter.toRecordDTO(paciente,
                clinicalHistoryEntryService.listarDePaciente(patientId), patientDocumentService.listarDePaciente(patientId));
        if (!ClinicalAccess.isFull()) {
            registro.setPositiveStudies(null);
        }
        auditEventService.registrar(userAccountService.usuarioActual(), "CLINICAL_HISTORY_READ", "PATIENT", patientId, Map.of());
        return registro;
    }

    public ClinicalHistoryEntryDTO agregarEntrada(UUID patientId, ClinicalHistoryEntryDTO dto) {
        return clinicalHistoryEntryService.agregar(obtenerPaciente(patientId), dto);
    }

    @Transactional(readOnly = true)
    public List<PatientDocumentDTO> documentos(UUID patientId) {
        obtenerPaciente(patientId);
        return patientDocumentService.listarDePaciente(patientId);
    }

    public PatientDocumentDTO subirDocumento(UUID patientId, MultipartFile archivo, DocumentCategory categoria,
                                             String descripcion) {
        return patientDocumentService.subir(obtenerPaciente(patientId), archivo, categoria, descripcion);
    }

    public DocumentContentDTO contenidoDocumento(UUID patientId, UUID documentId) {
        obtenerPaciente(patientId);
        return patientDocumentService.contenido(patientId, documentId);
    }

    private Patient obtenerPaciente(UUID patientId) {
        return patientService.buscarEntidad(patientId).filter(paciente -> !paciente.isEliminado())
                .orElseThrow(() -> new ErrorServiceException(HttpStatus.NOT_FOUND, "PATIENT_NOT_FOUND", "Paciente no encontrado"));
    }
}
