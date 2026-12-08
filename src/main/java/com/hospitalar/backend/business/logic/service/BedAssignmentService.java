package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.domain.entity.BedAssignment;
import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import com.hospitalar.backend.business.logic.dto.BedAssignmentDTO;
import com.hospitalar.backend.business.logic.dto.EndBedAssignmentDTO;
import com.hospitalar.backend.business.logic.dto.adapter.BedAssignmentAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.logic.util.ControlVersion;
import com.hospitalar.backend.business.persistence.repository.BedAssignmentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(rollbackFor = Exception.class)
public class BedAssignmentService extends BaseService<BedAssignment, BedAssignmentDTO> {
    private final BedService bedService;
    private final UserAccountService userAccountService;
    private final AuditEventService auditEventService;

    public BedAssignmentService(BedAssignmentRepository repository, BedAssignmentAdapter adaptador,
                                BedService bedService, UserAccountService userAccountService,
                                AuditEventService auditEventService) {
        super(repository, adaptador);
        this.bedService = bedService;
        this.userAccountService = userAccountService;
        this.auditEventService = auditEventService;
    }

    /** Recibe la cama y el paciente ya obtenidos y con la versión verificada por BedAssignmentFacadeService. */
    public BedAssignmentDTO asignar(Bed cama, Patient paciente) {
        if (cama.getStatus() != BedStatus.AVAILABLE) {
            throw ErrorServiceException.conflicto("BED_NOT_AVAILABLE", "La cama no está disponible");
        }
        if (!paciente.isActive()) {
            throw ErrorServiceException.conflicto("PATIENT_INACTIVE", "El paciente está inactivo");
        }
        UserAccount actor = userAccountService.usuarioActual();
        try {
            BedAssignment asignacion = repository.saveAndFlush(
                    new BedAssignment(cama, paciente, actor.getId(), Instant.now()));
            bedService.marcarOcupada(cama);
            auditEventService.registrar(actor, "BED_ASSIGNED", "BED_ASSIGNMENT", asignacion.getId(),
                    Map.of("bedId", cama.getId(), "patientId", paciente.getId()));
            return aDTO(asignacion);
        } catch (DataIntegrityViolationException e) {
            throw ErrorServiceException.conflicto("ACTIVE_ASSIGNMENT_CONFLICT",
                    "La cama o el paciente ya tienen una asignación activa");
        }
    }

    public BedAssignmentDTO finalizar(UUID id, EndBedAssignmentDTO dto) {
        BedAssignment asignacion = obtenerEntidad(id);
        ControlVersion.verificar(asignacion.getVersion(), dto.getAssignmentVersion());
        if (asignacion.getEndedAt() != null) {
            throw ErrorServiceException.conflicto("ASSIGNMENT_ALREADY_ENDED", "La asignación ya finalizó");
        }
        UserAccount actor = userAccountService.usuarioActual();
        asignacion.setEndedAt(Instant.now());
        asignacion.setEndedBy(actor.getId());
        asignacion.setEndReason(dto.getReason());
        bedService.marcarDisponible(asignacion.getBed());
        BedAssignment guardada = repository.saveAndFlush(asignacion);
        auditEventService.registrar(actor, "BED_UNASSIGNED", "BED_ASSIGNMENT", id,
                Map.of("reasonProvided", dto.getReason() != null));
        return aDTO(guardada);
    }

    /** Eliminar una asignación activa también la finaliza y libera la cama. */
    @Override
    public void baja(UUID id, Long version) {
        BedAssignment asignacion = obtenerEntidad(id);
        ControlVersion.verificar(asignacion.getVersion(), version);
        UserAccount actor = userAccountService.usuarioActual();
        boolean estabaActiva = asignacion.getEndedAt() == null;
        if (estabaActiva) {
            asignacion.setEndedAt(Instant.now());
            asignacion.setEndedBy(actor.getId());
            asignacion.setEndReason("Eliminada desde administración web");
            bedService.marcarDisponible(asignacion.getBed());
        }
        asignacion.setEliminado(true);
        repository.save(asignacion);
        auditEventService.registrar(actor, "BED_ASSIGNMENT_DELETED", "BED_ASSIGNMENT", id,
                Map.of("endedActiveAssignment", estabaActiva));
    }

    @Transactional(readOnly = true)
    public List<BedAssignmentDTO> historialDeCama(UUID bedId) {
        bedService.buscarEntidad(bedId).filter(cama -> !cama.isEliminado())
                .orElseThrow(() -> ErrorServiceException.noEncontrado("Cama no encontrada"));
        return adaptador.listDTO(((BedAssignmentRepository) repository)
                .findByBedIdAndEliminadoFalseOrderByStartedAtDesc(bedId));
    }

    @Transactional(readOnly = true)
    public Optional<BedAssignment> buscarActivaDeCama(UUID bedId) {
        return ((BedAssignmentRepository) repository).findByBedIdAndEndedAtIsNullAndEliminadoFalse(bedId);
    }

    @Transactional(readOnly = true)
    public boolean tieneAsignacionActiva(UUID patientId) {
        return ((BedAssignmentRepository) repository).existsByPatientIdAndEndedAtIsNullAndEliminadoFalse(patientId);
    }

    @Override
    protected String mensajeNoEncontrada() {
        return "Asignación no encontrada";
    }
}
