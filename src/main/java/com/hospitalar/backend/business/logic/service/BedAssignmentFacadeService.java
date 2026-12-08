package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.logic.dto.BedAssignmentDTO;
import com.hospitalar.backend.business.logic.dto.CreateBedAssignmentDTO;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.logic.util.ControlVersion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordina la asignación de una cama a un paciente. Existe porque PatientService consulta las asignaciones
 * activas antes de una baja, así que BedAssignmentService no puede depender de PatientService.
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class BedAssignmentFacadeService {
    private final BedService bedService;
    private final PatientService patientService;
    private final BedAssignmentService bedAssignmentService;

    public BedAssignmentFacadeService(BedService bedService, PatientService patientService,
                                      BedAssignmentService bedAssignmentService) {
        this.bedService = bedService;
        this.patientService = patientService;
        this.bedAssignmentService = bedAssignmentService;
    }

    public BedAssignmentDTO asignar(CreateBedAssignmentDTO dto) {
        Bed cama = bedService.buscarEntidad(dto.getBedId()).filter(b -> !b.isEliminado())
                .orElseThrow(() -> ErrorServiceException.noEncontrado("Cama no encontrada"));
        Patient paciente = patientService.buscarEntidad(dto.getPatientId()).filter(p -> !p.isEliminado())
                .orElseThrow(() -> ErrorServiceException.noEncontrado("Paciente no encontrado"));
        ControlVersion.verificar(cama.getVersion(), dto.getBedVersion());
        ControlVersion.verificar(paciente.getVersion(), dto.getPatientVersion());
        return bedAssignmentService.asignar(cama, paciente);
    }
}
