package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.ClinicalHistoryEntry;
import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.HistoryEntryType;
import com.hospitalar.backend.business.logic.dto.ClinicalHistoryEntryDTO;
import com.hospitalar.backend.business.logic.dto.adapter.ClinicalHistoryEntryAdapter;
import com.hospitalar.backend.business.persistence.repository.ClinicalHistoryEntryRepository;
import com.hospitalar.backend.security.ClinicalAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(rollbackFor = Exception.class)
public class ClinicalHistoryEntryService extends BaseService<ClinicalHistoryEntry, ClinicalHistoryEntryDTO> {
    private final UserAccountService userAccountService;
    private final AuditEventService auditEventService;

    public ClinicalHistoryEntryService(ClinicalHistoryEntryRepository repository, ClinicalHistoryEntryAdapter adaptador,
                                       UserAccountService userAccountService, AuditEventService auditEventService) {
        super(repository, adaptador);
        this.userAccountService = userAccountService;
        this.auditEventService = auditEventService;
    }

    /** Enfermería sólo ve las notas de enfermería. */
    @Transactional(readOnly = true)
    public List<ClinicalHistoryEntryDTO> listarDePaciente(UUID patientId) {
        boolean completa = ClinicalAccess.isFull();
        return ((ClinicalHistoryEntryRepository) repository)
                .findByPatient_IdAndEliminadoFalseOrderByOccurredAtDescCreatedAtDesc(patientId).stream()
                .filter(entrada -> completa || entrada.getEntryType() == HistoryEntryType.NURSING)
                .map(adaptador::toDTO).toList();
    }

    /** El autor es el usuario autenticado y el tipo de entrada sale de su rol. */
    public ClinicalHistoryEntryDTO agregar(Patient paciente, ClinicalHistoryEntryDTO dto) {
        UserAccount actor = userAccountService.usuarioActual();
        ClinicalHistoryEntry entrada = adaptador.toEntity(dto);
        entrada.setPatient(paciente);
        if (entrada.getOccurredAt() == null) {
            entrada.setOccurredAt(Instant.now());
        }
        entrada.setAuthorId(actor.getId());
        entrada.setAuthorName(actor.getDisplayName());
        entrada.setEntryType(ClinicalAccess.isFull() ? HistoryEntryType.MEDICAL : HistoryEntryType.NURSING);
        ClinicalHistoryEntry guardada = repository.saveAndFlush(entrada);
        auditEventService.registrar(actor, "CLINICAL_HISTORY_ENTRY_ADDED", "PATIENT", paciente.getId(),
                Map.of("entryId", guardada.getId()));
        return adaptador.toDTO(guardada);
    }
}
