package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.domain.entity.BedAssignment;
import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.logic.dto.adapter.BedAdapter;
import com.hospitalar.backend.business.logic.dto.adapter.BedAssignmentAdapter;
import com.hospitalar.backend.business.logic.dto.adapter.PatientAdapter;
import com.hospitalar.backend.business.logic.dto.adapter.UserAccountAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.persistence.repository.BedAssignmentRepository;
import com.hospitalar.backend.business.persistence.repository.BedRepository;
import com.hospitalar.backend.business.persistence.repository.PatientRepository;
import com.hospitalar.backend.business.persistence.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogicalDeletionTest {
    private final UserAccountService userAccountService = mock(UserAccountService.class);
    private final AuditEventService auditEventService = mock(AuditEventService.class);
    private final BedService bedService = mock(BedService.class);

    @Test
    void deletingActiveAssignmentEndsItAndReleasesBed() {
        BedAssignmentRepository assignments = mock(BedAssignmentRepository.class);
        BedAssignmentService service = new BedAssignmentService(assignments, new BedAssignmentAdapter(), bedService,
                userAccountService, auditEventService);
        Bed bed = new Bed("C-1", "A", "101", "qr-1");
        bed.setStatus(BedStatus.OCCUPIED);
        UserAccount actor = actor();
        BedAssignment assignment = new BedAssignment(bed, patient(), actor.getId(), Instant.now());
        UUID id = UUID.randomUUID();
        when(assignments.findByIdAndEliminadoFalse(id)).thenReturn(Optional.of(assignment));
        when(userAccountService.usuarioActual()).thenReturn(actor);

        service.baja(id, 0L);

        assertThat(assignment.isEliminado()).isTrue();
        assertThat(assignment.getEndedAt()).isNotNull();
        assertThat(assignment.getEndedBy()).isEqualTo(actor.getId());
        verify(bedService).marcarDisponible(bed);
        verify(auditEventService).registrar(actor, "BED_ASSIGNMENT_DELETED", "BED_ASSIGNMENT", id,
                Map.of("endedActiveAssignment", true));
    }

    @Test
    void activeAssignmentPreventsBedAndPatientDeletion() {
        BedRepository beds = mock(BedRepository.class);
        PatientRepository patients = mock(PatientRepository.class);
        BedAssignmentService assignments = mock(BedAssignmentService.class);
        BedService realBedService = new BedService(beds, new BedAdapter(), new QrIdentifierService(),
                userAccountService, auditEventService);
        PatientService patientService = new PatientService(patients, new PatientAdapter(), assignments,
                userAccountService, auditEventService);
        Bed bed = new Bed("C-2", "A", "102", "qr-2");
        bed.setStatus(BedStatus.OCCUPIED);
        Patient patient = patient();
        UUID bedId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        ReflectionTestUtils.setField(patient, "id", patientId);
        when(beds.findByIdAndEliminadoFalse(bedId)).thenReturn(Optional.of(bed));
        when(patients.findByIdAndEliminadoFalse(patientId)).thenReturn(Optional.of(patient));
        when(assignments.tieneAsignacionActiva(patientId)).thenReturn(true);

        assertThatThrownBy(() -> realBedService.baja(bedId, 0L))
                .isInstanceOf(ErrorServiceException.class).extracting("code").isEqualTo("BED_HAS_ACTIVE_ASSIGNMENT");
        assertThatThrownBy(() -> patientService.baja(patientId, 0L))
                .isInstanceOf(ErrorServiceException.class).extracting("code").isEqualTo("PATIENT_HAS_ACTIVE_ASSIGNMENT");
        assertThat(bed.isEliminado()).isFalse();
        assertThat(patient.isEliminado()).isFalse();
        verify(userAccountService, never()).usuarioActual();
    }

    @Test
    void deletingUserDisablesIdentityAndPreventsSelfDeletion() {
        KeycloakAdminService keycloak = mock(KeycloakAdminService.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        UserAccountService service = spy(new UserAccountService(users, new UserAccountAdapter(), keycloak, auditEventService));
        UserAccount actor = actor();
        UserAccount target = new UserAccount("subject-2", "other", "Other", Set.of(Role.MEDICO));
        UUID targetId = UUID.randomUUID();
        ReflectionTestUtils.setField(target, "id", targetId);
        doReturn(actor).when(service).usuarioActual();
        when(users.findByIdAndEliminadoFalse(targetId)).thenReturn(Optional.of(target));
        when(users.findByIdAndEliminadoFalse(actor.getId())).thenReturn(Optional.of(actor));

        assertThatThrownBy(() -> service.baja(actor.getId(), 0L))
                .isInstanceOf(ErrorServiceException.class).extracting("code").isEqualTo("SELF_LOCKOUT");
        service.baja(targetId, 0L);

        assertThat(target.isEliminado()).isTrue();
        assertThat(target.isEnabled()).isFalse();
        verify(keycloak).update(eq("subject-2"), eq("other"), eq("Other"), eq(false), eq(Set.of(Role.MEDICO)));
    }

    private static Patient patient() {
        Patient patient = new Patient();
        patient.setFictionalDocument("DOC-1");
        patient.setGivenName("Ana");
        patient.setFamilyName("Test");
        patient.setBirthDate(LocalDate.of(1990, 1, 1));
        patient.setSex("F");
        patient.setAdmissionReason("Control");
        return patient;
    }

    private static UserAccount actor() {
        UserAccount user = new UserAccount("subject-1", "root", "Root", Set.of(Role.ROOT));
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
