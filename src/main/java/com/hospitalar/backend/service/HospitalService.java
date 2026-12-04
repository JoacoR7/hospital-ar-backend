package com.hospitalar.backend.service;

import com.hospitalar.backend.domain.Bed;
import com.hospitalar.backend.domain.BedAssignment;
import com.hospitalar.backend.domain.BedStatus;
import com.hospitalar.backend.domain.Patient;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.BedAssignmentRepository;
import com.hospitalar.backend.repository.BedRepository;
import com.hospitalar.backend.repository.PatientRepository;
import com.hospitalar.backend.security.ClinicalAccess;
import com.hospitalar.backend.web.ApiModels;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class HospitalService {
    private final BedRepository beds;
    private final PatientRepository patients;
    private final BedAssignmentRepository assignments;
    private final QrIdentifierService qrIds;
    private final CurrentUserService currentUsers;
    private final AuditService audit;

    public HospitalService(BedRepository beds, PatientRepository patients, BedAssignmentRepository assignments,
                           QrIdentifierService qrIds, CurrentUserService currentUsers, AuditService audit) {
        this.beds = beds; this.patients = patients; this.assignments = assignments;
        this.qrIds = qrIds; this.currentUsers = currentUsers; this.audit = audit;
    }

    public Page<ApiModels.BedResponse> listBeds(Pageable pageable) { return beds.findByEliminadoFalse(pageable).map(this::bedDto); }
    public ApiModels.BedResponse getBed(UUID id) { return bedDto(requireBed(id)); }

    @Transactional
    public ApiModels.BedResponse createBed(ApiModels.BedRequest request, Authentication auth) {
        UserAccount actor = currentUsers.require(auth);
        Bed bed = beds.save(new Bed(request.visibleCode(), request.sector(), request.room(), qrIds.generate()));
        audit.record(actor, "BED_CREATED", "BED", bed.getId(), Map.of("visibleCode", bed.getVisibleCode()));
        return bedDto(bed);
    }

    @Transactional
    public ApiModels.BedResponse updateBed(UUID id, ApiModels.BedRequest request, Authentication auth) {
        Bed bed = requireBed(id);
        requireVersion(bed.getVersion(), request.version());
        BedStatus requested = request.status() == null ? bed.getStatus() : request.status();
        boolean hasAssignment = assignments.findByBedIdAndEndedAtIsNullAndEliminadoFalse(id).isPresent();
        if (hasAssignment && requested != BedStatus.OCCUPIED)
            throw new DomainException(HttpStatus.UNPROCESSABLE_CONTENT, "BED_HAS_ACTIVE_ASSIGNMENT", "La cama tiene una asignación activa");
        if (!hasAssignment && requested == BedStatus.OCCUPIED)
            throw new DomainException(HttpStatus.UNPROCESSABLE_CONTENT, "BED_OCCUPIED_REQUIRES_ASSIGNMENT", "El estado ocupado sólo se establece mediante una asignación");
        bed.update(request.visibleCode(), request.sector(), request.room(), requested);
        UserAccount actor = currentUsers.require(auth);
        audit.record(actor, "BED_UPDATED", "BED", id, Map.of("fields", List.of("visibleCode", "sector", "room", "status")));
        return bedDto(bed);
    }

    @Transactional
    public ApiModels.QrMetadata rotateQr(UUID id, Authentication auth) {
        Bed bed = requireBed(id);
        bed.rotateQr(qrIds.generate());
        UserAccount actor = currentUsers.require(auth);
        audit.record(actor, "BED_QR_ROTATED", "BED", id, Map.of("qrVersion", bed.getQrVersion()));
        return qrDto(bed);
    }

    @Transactional
    public ApiModels.QrMetadata qr(UUID id, Authentication auth) {
        Bed bed = requireBed(id);
        audit.record(currentUsers.require(auth), "BED_QR_READ", "BED", bed.getId(), Map.of("qrVersion", bed.getQrVersion()));
        return qrDto(bed);
    }

    @Transactional
    public void deleteBed(UUID id, long version, Authentication auth) {
        Bed bed = requireBed(id);
        requireVersion(bed.getVersion(), version);
        if (assignments.findByBedIdAndEndedAtIsNullAndEliminadoFalse(id).isPresent())
            throw new DomainException(HttpStatus.CONFLICT, "BED_HAS_ACTIVE_ASSIGNMENT", "Finalice la asignación antes de eliminar la cama");
        bed.markEliminado();
        audit.record(currentUsers.require(auth), "BED_DELETED", "BED", id, Map.of("visibleCode", bed.getVisibleCode()));
    }

    public Page<ApiModels.PatientResponse> listPatients(Pageable pageable, Authentication auth) { return patients.findByEliminadoFalse(pageable).map(p -> patientDto(p, auth)); }
    public ApiModels.PatientResponse getPatient(UUID id, Authentication auth) { return patientDto(requirePatient(id), auth); }

    @Transactional
    public ApiModels.PatientResponse createPatient(ApiModels.PatientRequest r, Authentication auth) {
        Patient patient = patients.save(new Patient(r.fictionalDocument(), r.givenName(), r.familyName(), r.birthDate(),
                r.sex(), r.admissionReason(), safe(r.baseConditions()), safeMap(r.vitalSigns()), safe(r.dailyEvolution()),
                safe(r.currentTreatment()), safe(r.indications()), safe(r.positiveStudies())));
        audit.record(currentUsers.require(auth), "PATIENT_CREATED", "PATIENT", patient.getId(), Map.of("fields", List.of("administrative", "clinical")));
        return patientDto(patient, auth);
    }

    @Transactional
    public ApiModels.PatientResponse updatePatient(UUID id, ApiModels.PatientRequest r, Authentication auth) {
        Patient patient = requirePatient(id);
        requireVersion(patient.getVersion(), r.version());
        patient.update(r.fictionalDocument(), r.givenName(), r.familyName(), r.birthDate(), r.sex(), r.admissionReason(),
                safe(r.baseConditions()), safeMap(r.vitalSigns()), safe(r.dailyEvolution()), safe(r.currentTreatment()),
                safe(r.indications()), safe(r.positiveStudies()));
        audit.record(currentUsers.require(auth), "PATIENT_UPDATED", "PATIENT", id,
                Map.of("fields", List.of("administrative", "clinical"), "clinicalValues", "REDACTED"));
        return patientDto(patient, auth);
    }

    @Transactional
    public ApiModels.PatientResponse updateVitalSigns(UUID id, ApiModels.VitalSignsRequest r, Authentication auth) {
        Patient patient = requirePatient(id);
        requireVersion(patient.getVersion(), r.version());
        Map<String, String> vitalSigns = new LinkedHashMap<>(patient.getVitalSigns());
        replaceVitalSign(vitalSigns, "heartRate", r.heartRate());
        replaceVitalSign(vitalSigns, "bloodPressure", r.bloodPressure());
        replaceVitalSign(vitalSigns, "temperature", r.temperature());
        replaceVitalSign(vitalSigns, "oxygenSaturation", r.oxygenSaturation());
        replaceVitalSign(vitalSigns, "respiratoryRate", r.respiratoryRate());
        patient.updateVitalSigns(vitalSigns);
        patients.flush();
        audit.record(currentUsers.require(auth), "VITAL_SIGNS_UPDATED", "PATIENT", id,
                Map.of("fields", List.of("vitalSigns"), "clinicalValues", "REDACTED"));
        return patientDto(patient, auth);
    }

    private void replaceVitalSign(Map<String, String> vitalSigns, String key, String value) {
        if (value == null) return;
        if (value.isBlank()) vitalSigns.remove(key);
        else vitalSigns.put(key, value.trim());
    }

    @Transactional
    public void deletePatient(UUID id, long version, Authentication auth) {
        Patient patient = requirePatient(id);
        requireVersion(patient.getVersion(), version);
        if (assignments.findByPatientIdAndEndedAtIsNullAndEliminadoFalse(id).isPresent())
            throw new DomainException(HttpStatus.CONFLICT, "PATIENT_HAS_ACTIVE_ASSIGNMENT", "Finalice la asignación antes de eliminar el paciente");
        patient.markEliminado();
        audit.record(currentUsers.require(auth), "PATIENT_DELETED", "PATIENT", id, Map.of("clinicalValues", "REDACTED"));
    }

    @Transactional
    public ApiModels.AssignmentResponse assign(ApiModels.CreateAssignmentRequest r, Authentication auth) {
        Bed bed = requireBed(r.bedId());
        Patient patient = requirePatient(r.patientId());
        requireVersion(bed.getVersion(), r.bedVersion());
        requireVersion(patient.getVersion(), r.patientVersion());
        if (bed.getStatus() != BedStatus.AVAILABLE)
            throw new DomainException(HttpStatus.CONFLICT, "BED_NOT_AVAILABLE", "La cama no está disponible");
        if (!patient.isActive())
            throw new DomainException(HttpStatus.CONFLICT, "PATIENT_INACTIVE", "El paciente está inactivo");
        UserAccount actor = currentUsers.require(auth);
        try {
            BedAssignment assignment = assignments.saveAndFlush(new BedAssignment(bed, patient, actor.getId()));
            bed.markOccupied();
            audit.record(actor, "BED_ASSIGNED", "BED_ASSIGNMENT", assignment.getId(),
                    Map.of("bedId", bed.getId(), "patientId", patient.getId()));
            return assignmentDto(assignment);
        } catch (DataIntegrityViolationException e) {
            throw new DomainException(HttpStatus.CONFLICT, "ACTIVE_ASSIGNMENT_CONFLICT", "La cama o el paciente ya tienen una asignación activa");
        }
    }

    @Transactional
    public ApiModels.AssignmentResponse endAssignment(UUID id, ApiModels.EndAssignmentRequest r, Authentication auth) {
        BedAssignment assignment = assignments.findByIdAndEliminadoFalse(id).orElseThrow(() -> notFound("Asignación"));
        requireVersion(assignment.getVersion(), r.assignmentVersion());
        if (assignment.getEndedAt() != null)
            throw new DomainException(HttpStatus.CONFLICT, "ASSIGNMENT_ALREADY_ENDED", "La asignación ya finalizó");
        UserAccount actor = currentUsers.require(auth);
        assignment.end(actor.getId(), r.reason());
        assignment.getBed().markAvailable();
        audit.record(actor, "BED_UNASSIGNED", "BED_ASSIGNMENT", id, Map.of("reasonProvided", r.reason() != null));
        return assignmentDto(assignment);
    }

    @Transactional
    public void deleteAssignment(UUID id, long version, Authentication auth) {
        BedAssignment assignment = assignments.findByIdAndEliminadoFalse(id).orElseThrow(() -> notFound("Asignación"));
        requireVersion(assignment.getVersion(), version);
        UserAccount actor = currentUsers.require(auth);
        boolean wasActive = assignment.getEndedAt() == null;
        if (wasActive) {
            assignment.end(actor.getId(), "Eliminada desde administración web");
            assignment.getBed().markAvailable();
        }
        assignment.markEliminado();
        audit.record(actor, "BED_ASSIGNMENT_DELETED", "BED_ASSIGNMENT", id, Map.of("endedActiveAssignment", wasActive));
    }

    public List<ApiModels.AssignmentResponse> assignmentHistory(UUID bedId) {
        requireBed(bedId);
        return assignments.findByBedIdAndEliminadoFalseOrderByStartedAtDesc(bedId).stream().map(this::assignmentDto).toList();
    }

    @Transactional
    public ApiModels.QrScanResponse scan(ApiModels.QrScanRequest request, Authentication auth) {
        UserAccount actor = currentUsers.require(auth);
        Bed bed = beds.findByQrPublicIdAndEliminadoFalse(qrIds.extract(request.qrPublicId())).orElseThrow(() ->
                new DomainException(HttpStatus.NOT_FOUND, "QR_NOT_FOUND", "Identificador QR inválido"));
        if (bed.getStatus() == BedStatus.DISABLED)
            throw new DomainException(HttpStatus.NOT_FOUND, "QR_NOT_FOUND", "Identificador QR inválido");
        BedAssignment assignment = assignments.findByBedIdAndEndedAtIsNullAndEliminadoFalse(bed.getId()).orElse(null);
        String outcome = assignment != null ? "OCCUPIED" : bed.getStatus().name();
        ApiModels.ScanPatient patient = assignment == null ? null : scanPatient(assignment.getPatient(), auth);
        boolean root = ClinicalAccess.has(auth, "ROOT");
        ApiModels.BedAdmin bedAdmin = root ? new ApiModels.BedAdmin(bed.getId(), bed.getVersion(), bed.getQrVersion(), bed.getQrRotatedAt()) : null;
        ApiModels.PatientAdmin patientAdmin = root && assignment != null
                ? new ApiModels.PatientAdmin(assignment.getPatient().getId(), assignment.getPatient().getFictionalDocument(),
                assignment.getPatient().getBirthDate(), assignment.getPatient().isActive(), assignment.getPatient().getVersion()) : null;
        ApiModels.AssignmentAdmin assignmentAdmin = root && assignment != null
                ? new ApiModels.AssignmentAdmin(assignment.getId(), assignment.getStartedAt(), assignment.getAssignedBy(), assignment.getVersion()) : null;
        audit.record(actor, "QR_SCANNED", "BED", bed.getId(), Map.of("outcome", outcome));
        return new ApiModels.QrScanResponse(outcome, Instant.now(),
                new ApiModels.ScanBed(bed.getVisibleCode(), bed.getSector(), bed.getRoom(), bed.getStatus()),
                patient, bedAdmin, patientAdmin, assignmentAdmin);
    }

    private ApiModels.ScanPatient scanPatient(Patient p, Authentication auth) {
        int age = Period.between(p.getBirthDate(), LocalDate.now()).getYears();
        return new ApiModels.ScanPatient(p.getGivenName() + " " + p.getFamilyName(), age, p.getSex(),
                p.getAdmissionReason(), p.getBaseConditions(), p.getVitalSigns(), p.getDailyEvolution(),
                p.getCurrentTreatment(), p.getIndications(), studies(p, auth), p.getUpdatedAt(), p.getId());
    }

    private Bed requireBed(UUID id) { return beds.findByIdAndEliminadoFalse(id).orElseThrow(() -> notFound("Cama")); }
    private Patient requirePatient(UUID id) { return patients.findByIdAndEliminadoFalse(id).orElseThrow(() -> notFound("Paciente")); }
    private DomainException notFound(String type) { return new DomainException(HttpStatus.NOT_FOUND, "NOT_FOUND", type + " no encontrado"); }
    private void requireVersion(long actual, Long supplied) {
        if (supplied == null || actual != supplied)
            throw new DomainException(HttpStatus.CONFLICT, "STALE_VERSION", "El recurso fue modificado; recargue antes de continuar");
    }
    private List<String> safe(List<String> value) { return value == null ? List.of() : value; }
    private Map<String, String> safeMap(Map<String, String> value) { return value == null ? Map.of() : value; }
    private ApiModels.BedResponse bedDto(Bed b) { return new ApiModels.BedResponse(b.getId(), b.getVisibleCode(), b.getSector(), b.getRoom(), b.getStatus(), b.getQrVersion(), b.getQrRotatedAt(), b.getVersion()); }
    private ApiModels.PatientResponse patientDto(Patient p, Authentication auth) { return new ApiModels.PatientResponse(p.getId(), p.getFictionalDocument(), p.getGivenName(), p.getFamilyName(), p.getBirthDate(), p.getSex(), p.isActive(), p.getAdmissionReason(), p.getBaseConditions(), p.getVitalSigns(), p.getDailyEvolution(), p.getCurrentTreatment(), p.getIndications(), studies(p, auth), p.getVersion()); }
    private List<String> studies(Patient p, Authentication auth) { return ClinicalAccess.isFull(auth) ? p.getPositiveStudies() : null; }
    private ApiModels.AssignmentResponse assignmentDto(BedAssignment a) { return new ApiModels.AssignmentResponse(a.getId(), a.getBed().getId(), a.getPatient().getId(), a.getStartedAt(), a.getEndedAt(), a.getAssignedBy(), a.getEndedBy(), a.getEndReason(), a.getVersion()); }
    private ApiModels.QrMetadata qrDto(Bed b) { return new ApiModels.QrMetadata("hospitalar://bed/" + b.getQrPublicId(), b.getQrVersion(), b.getQrRotatedAt()); }
}
