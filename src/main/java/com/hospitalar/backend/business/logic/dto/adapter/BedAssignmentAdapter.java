package com.hospitalar.backend.business.logic.dto.adapter;

import com.hospitalar.backend.business.domain.entity.BedAssignment;
import com.hospitalar.backend.business.logic.dto.AssignmentAdminDTO;
import com.hospitalar.backend.business.logic.dto.BedAssignmentDTO;
import org.springframework.stereotype.Component;

@Component
public class BedAssignmentAdapter extends BaseAdapter<BedAssignment, BedAssignmentDTO> {
    /** La cama y el paciente los asigna BedAssignmentService con las entidades ya validadas. */
    @Override
    public BedAssignment toEntity(BedAssignmentDTO dto) {
        if (dto == null) return null;
        BedAssignment asignacion = new BedAssignment();
        asignacion.setStartedAt(dto.getStartedAt());
        asignacion.setEndedAt(dto.getEndedAt());
        asignacion.setAssignedBy(dto.getAssignedBy());
        asignacion.setEndedBy(dto.getEndedBy());
        asignacion.setEndReason(dto.getEndReason());
        return asignacion;
    }

    @Override
    public BedAssignmentDTO toDTO(BedAssignment entidad) {
        if (entidad == null) return null;
        return BedAssignmentDTO.builder().id(entidad.getId()).version(entidad.getVersion())
                .bedId(entidad.getBed().getId()).patientId(entidad.getPatient().getId())
                .startedAt(entidad.getStartedAt()).endedAt(entidad.getEndedAt())
                .assignedBy(entidad.getAssignedBy()).endedBy(entidad.getEndedBy()).endReason(entidad.getEndReason())
                .build();
    }

    public AssignmentAdminDTO toAdminDTO(BedAssignment asignacion) {
        return AssignmentAdminDTO.builder().assignmentId(asignacion.getId()).startedAt(asignacion.getStartedAt())
                .assignedByUserId(asignacion.getAssignedBy()).version(asignacion.getVersion()).build();
    }
}
