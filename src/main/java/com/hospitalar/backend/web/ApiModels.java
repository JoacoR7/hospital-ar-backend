package com.hospitalar.backend.web;

import com.hospitalar.backend.domain.BedStatus;
import com.hospitalar.backend.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ApiModels {
    private ApiModels() {}

    public record BedRequest(@NotBlank @Size(max = 40) String visibleCode,
                             @NotBlank @Size(max = 80) String sector,
                             @NotBlank @Size(max = 80) String room,
                             BedStatus status,
                             Long version) {}

    public record BedResponse(UUID id, String visibleCode, String sector, String room, BedStatus status,
                              int qrVersion, Instant qrRotatedAt, long version) {}

    public record PatientRequest(@NotBlank @Size(max = 40) String fictionalDocument,
                                 @NotBlank @Size(max = 100) String givenName,
                                 @NotBlank @Size(max = 100) String familyName,
                                 @NotNull @Past LocalDate birthDate,
                                 @NotBlank @Size(max = 30) String sex,
                                 @NotBlank @Size(max = 2000) String admissionReason,
                                 List<@NotBlank String> baseConditions,
                                 Map<String, String> vitalSigns,
                                 List<@NotBlank String> dailyEvolution,
                                 List<@NotBlank String> currentTreatment,
                                 List<@NotBlank String> indications,
                                 List<@NotBlank String> positiveStudies,
                                 Long version) {}

    public record PatientResponse(UUID id, String fictionalDocument, String givenName, String familyName,
                                  LocalDate birthDate, String sex, boolean active, String admissionReason,
                                  List<String> baseConditions, Map<String, String> vitalSigns,
                                  List<String> dailyEvolution, List<String> currentTreatment,
                                  List<String> indications, List<String> positiveStudies, long version) {}

    /** Un valor nulo conserva el registrado; uno vacío lo quita. */
    public record VitalSignsRequest(@Size(max = 40) String heartRate, @Size(max = 40) String bloodPressure,
                                    @Size(max = 40) String temperature, @Size(max = 40) String oxygenSaturation,
                                    @Size(max = 40) String respiratoryRate, @NotNull Long version) {}

    public record CreateAssignmentRequest(@NotNull UUID bedId, @NotNull UUID patientId,
                                          @NotNull Long bedVersion, @NotNull Long patientVersion) {}
    public record EndAssignmentRequest(@Size(max = 500) String reason, @NotNull Long assignmentVersion) {}
    public record AssignmentResponse(UUID id, UUID bedId, UUID patientId, Instant startedAt, Instant endedAt,
                                     UUID assignedBy, UUID endedBy, String endReason, long version) {}

    public record QrScanRequest(@NotBlank @Size(max = 512) String qrPublicId) {}
    public record ScanBed(String visibleCode, String sector, String room, BedStatus status) {}
    public record ScanPatient(String displayName, int age, String sex, String admissionReason,
                              List<String> baseConditions, Map<String, String> vitalSigns,
                              List<String> dailyEvolution, List<String> currentTreatment,
                              List<String> indications, List<String> positiveStudies, Instant clinicalUpdatedAt, UUID patientId) {}
    public record BedAdmin(UUID bedId, long version, int qrVersion, Instant qrRotatedAt) {}
    public record PatientAdmin(UUID patientId, String fictionalDocument, LocalDate birthDate,
                               boolean active, long version) {}
    public record AssignmentAdmin(UUID assignmentId, Instant startedAt, UUID assignedByUserId, long version) {}
    public record QrScanResponse(String outcome, Instant scannedAt, ScanBed bed, ScanPatient patient,
                                 BedAdmin bedAdmin, PatientAdmin patientAdmin, AssignmentAdmin assignmentAdmin) {}

    public record QrMetadata(String payload, int version, Instant rotatedAt) {}
    public enum LoginClient { WEB, MOBILE }
    public record LoginRequest(@NotBlank @Size(max = 120) String username,
                               @NotBlank @Size(max = 128) String password,
                               @NotNull LoginClient client) {}
    public record LoginResponse(String accessToken, Instant expiresAt) {}
    public record MeResponse(UUID userId, String username, String displayName, Set<Role> roles,
                             Set<String> permissions) {}
    public record CreateUserRequest(@NotBlank @Size(max = 120) String username,
                                    @NotBlank @Size(max = 160) String displayName,
                                    @NotBlank @Size(min = 12, max = 128) String initialPassword,
                                    @NotEmpty Set<Role> roles) {}
    public record UpdateUserRequest(@NotBlank @Size(max = 160) String displayName,
                                    boolean enabled, @NotEmpty Set<Role> roles,
                                    @NotNull Long version) {}
    public record UserResponse(UUID id, String username, String displayName, boolean enabled,
                               Set<Role> roles, long version) {}
    public record AuditResponse(UUID id, Instant occurredAt, String actorUsername, String action,
                                String entityType, UUID entityId, String outcome, UUID correlationId,
                                Map<String, Object> changesRedacted) {}
}
