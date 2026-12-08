package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.domain.entity.BedAssignment;
import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.logic.dto.QrScanDTO;
import com.hospitalar.backend.business.logic.dto.QrScanResultDTO;
import com.hospitalar.backend.business.logic.dto.ScanPatientDTO;
import com.hospitalar.backend.business.logic.dto.adapter.BedAdapter;
import com.hospitalar.backend.business.logic.dto.adapter.BedAssignmentAdapter;
import com.hospitalar.backend.business.logic.dto.adapter.PatientAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.security.ClinicalAccess;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

/**
 * Resolución de un QR escaneado: la cama, su paciente actual si está ocupada y, sólo para ROOT, los datos
 * administrativos. Un QR desconocido o de una cama deshabilitada responde 404 sin distinguir el caso.
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class QrScanService {
    private final BedService bedService;
    private final BedAssignmentService bedAssignmentService;
    private final UserAccountService userAccountService;
    private final AuditEventService auditEventService;
    private final QrIdentifierService qrIdentifierService;
    private final QrScanRateLimiter qrScanRateLimiter;
    private final BedAdapter bedAdapter;
    private final PatientAdapter patientAdapter;
    private final BedAssignmentAdapter bedAssignmentAdapter;

    public QrScanService(BedService bedService, BedAssignmentService bedAssignmentService,
                         UserAccountService userAccountService, AuditEventService auditEventService,
                         QrIdentifierService qrIdentifierService, QrScanRateLimiter qrScanRateLimiter,
                         BedAdapter bedAdapter, PatientAdapter patientAdapter, BedAssignmentAdapter bedAssignmentAdapter) {
        this.bedService = bedService;
        this.bedAssignmentService = bedAssignmentService;
        this.userAccountService = userAccountService;
        this.auditEventService = auditEventService;
        this.qrIdentifierService = qrIdentifierService;
        this.qrScanRateLimiter = qrScanRateLimiter;
        this.bedAdapter = bedAdapter;
        this.patientAdapter = patientAdapter;
        this.bedAssignmentAdapter = bedAssignmentAdapter;
    }

    public QrScanResultDTO escanear(QrScanDTO dto) {
        qrScanRateLimiter.requireAllowed(SecurityContextHolder.getContext().getAuthentication().getName());
        UserAccount actor = userAccountService.usuarioActual();
        Bed cama = bedService.buscarPorQr(qrIdentifierService.extract(dto.getQrPublicId()))
                .filter(encontrada -> encontrada.getStatus() != BedStatus.DISABLED)
                .orElseThrow(() -> new ErrorServiceException(HttpStatus.NOT_FOUND, "QR_NOT_FOUND", "Identificador QR inválido"));
        BedAssignment asignacion = bedAssignmentService.buscarActivaDeCama(cama.getId()).orElse(null);
        String resultado = asignacion != null ? "OCCUPIED" : cama.getStatus().name();
        boolean root = ClinicalAccess.has(Role.ROOT);

        QrScanResultDTO respuesta = QrScanResultDTO.builder().outcome(resultado).scannedAt(Instant.now())
                .bed(bedAdapter.toScanDTO(cama)).bedAdmin(root ? bedAdapter.toAdminDTO(cama) : null).build();
        if (asignacion != null) {
            ScanPatientDTO paciente = patientAdapter.toScanDTO(asignacion.getPatient());
            if (!ClinicalAccess.isFull()) {
                paciente.setPositiveStudies(null);
            }
            respuesta.setPatient(paciente);
            if (root) {
                respuesta.setPatientAdmin(patientAdapter.toAdminDTO(asignacion.getPatient()));
                respuesta.setAssignmentAdmin(bedAssignmentAdapter.toAdminDTO(asignacion));
            }
        }
        auditEventService.registrar(actor, "QR_SCANNED", "BED", cama.getId(), Map.of("outcome", resultado));
        return respuesta;
    }
}
