package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import com.hospitalar.backend.business.logic.dto.BedDTO;
import com.hospitalar.backend.business.logic.dto.QrMetadataDTO;
import com.hospitalar.backend.business.logic.dto.adapter.BedAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.persistence.repository.BedRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Camas y sus códigos QR. El estado OCCUPIED lo establece y lo quita únicamente BedAssignmentService, por lo
 * que una cama ocupada es una cama con asignación activa.
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class BedService extends BaseService<Bed, BedDTO> {
    private final BedAdapter bedAdapter;
    private final QrIdentifierService qrIdentifierService;
    private final UserAccountService userAccountService;
    private final AuditEventService auditEventService;

    public BedService(BedRepository repository, BedAdapter adaptador, QrIdentifierService qrIdentifierService,
                      UserAccountService userAccountService, AuditEventService auditEventService) {
        super(repository, adaptador);
        this.bedAdapter = adaptador;
        this.qrIdentifierService = qrIdentifierService;
        this.userAccountService = userAccountService;
        this.auditEventService = auditEventService;
    }

    @Override
    protected void preAlta(Bed cama) {
        cama.setQrPublicId(qrIdentifierService.generate());
    }

    @Override
    protected void postAlta(Bed cama) {
        auditEventService.registrar(userAccountService.usuarioActual(), "BED_CREATED", "BED", cama.getId(),
                Map.of("visibleCode", cama.getVisibleCode()));
    }

    @Override
    protected void preModificacion(Bed cama, BedDTO dto) {
        BedStatus pedido = dto.getStatus() == null ? cama.getStatus() : dto.getStatus();
        boolean ocupada = cama.getStatus() == BedStatus.OCCUPIED;
        if (ocupada && pedido != BedStatus.OCCUPIED) {
            throw new ErrorServiceException(HttpStatus.UNPROCESSABLE_ENTITY, "BED_HAS_ACTIVE_ASSIGNMENT",
                    "La cama tiene una asignación activa");
        }
        if (!ocupada && pedido == BedStatus.OCCUPIED) {
            throw new ErrorServiceException(HttpStatus.UNPROCESSABLE_ENTITY, "BED_OCCUPIED_REQUIRES_ASSIGNMENT",
                    "El estado ocupado sólo se establece mediante una asignación");
        }
    }

    @Override
    protected void postModificacion(Bed cama) {
        auditEventService.registrar(userAccountService.usuarioActual(), "BED_UPDATED", "BED", cama.getId(),
                Map.of("fields", List.of("visibleCode", "sector", "room", "status")));
    }

    @Override
    protected void validar(BaseUseCaseService useCase, Bed cama) {
        if (useCase == BaseUseCaseService.BAJA && cama.getStatus() == BedStatus.OCCUPIED) {
            throw ErrorServiceException.conflicto("BED_HAS_ACTIVE_ASSIGNMENT",
                    "Finalice la asignación antes de eliminar la cama");
        }
    }

    @Override
    protected void postBaja(Bed cama) {
        auditEventService.registrar(userAccountService.usuarioActual(), "BED_DELETED", "BED", cama.getId(),
                Map.of("visibleCode", cama.getVisibleCode()));
    }

    public QrMetadataDTO qr(UUID id) {
        Bed cama = obtenerEntidad(id);
        auditEventService.registrar(userAccountService.usuarioActual(), "BED_QR_READ", "BED", cama.getId(),
                Map.of("qrVersion", cama.getQrVersion()));
        return bedAdapter.toQrMetadataDTO(cama);
    }

    /** Invalida el QR impreso: el identificador anterior deja de resolver la cama. */
    public QrMetadataDTO rotarQr(UUID id) {
        Bed cama = obtenerEntidad(id);
        cama.setQrPublicId(qrIdentifierService.generate());
        cama.setQrVersion(cama.getQrVersion() + 1);
        cama.setQrRotatedAt(Instant.now());
        repository.save(cama);
        auditEventService.registrar(userAccountService.usuarioActual(), "BED_QR_ROTATED", "BED", id,
                Map.of("qrVersion", cama.getQrVersion()));
        return bedAdapter.toQrMetadataDTO(cama);
    }

    @Transactional(readOnly = true)
    public Optional<Bed> buscarPorQr(String qrPublicId) {
        return ((BedRepository) repository).findByQrPublicIdAndEliminadoFalse(qrPublicId);
    }

    public void marcarOcupada(Bed cama) {
        cama.setStatus(BedStatus.OCCUPIED);
        repository.save(cama);
    }

    public void marcarDisponible(Bed cama) {
        cama.setStatus(BedStatus.AVAILABLE);
        repository.save(cama);
    }

    @Override
    protected String mensajeNoEncontrada() {
        return "Cama no encontrada";
    }
}
