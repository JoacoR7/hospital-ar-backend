package com.hospitalar.backend.service;

import com.hospitalar.backend.domain.Bed;
import com.hospitalar.backend.domain.BedAssignment;
import com.hospitalar.backend.domain.BedStatus;
import com.hospitalar.backend.domain.Patient;
import com.hospitalar.backend.domain.Role;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.BedAssignmentRepository;
import com.hospitalar.backend.repository.BedRepository;
import com.hospitalar.backend.repository.PatientRepository;
import com.hospitalar.backend.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogicalDeletionTest {
    private final BedRepository beds = mock(BedRepository.class);
    private final PatientRepository patients = mock(PatientRepository.class);
    private final BedAssignmentRepository assignments = mock(BedAssignmentRepository.class);
    private final CurrentUserService currentUsers = mock(CurrentUserService.class);
    private final AuditService audit = mock(AuditService.class);
    private final Authentication auth = mock(Authentication.class);
    private final HospitalService hospital = new HospitalService(beds, patients, assignments,
            mock(QrIdentifierService.class), currentUsers, audit);

    @Test
    void deletingActiveAssignmentEndsItAndReleasesBed() {
        Bed bed = new Bed("C-1", "A", "101", "qr-1");
        bed.markOccupied();
        Patient patient = patient();
        UserAccount actor = actor();
        BedAssignment assignment = new BedAssignment(bed, patient, actor.getId());
        UUID id = UUID.randomUUID();
        when(assignments.findByIdAndEliminadoFalse(id)).thenReturn(Optional.of(assignment));
        when(currentUsers.require(auth)).thenReturn(actor);

        hospital.deleteAssignment(id, 0, auth);

        assertThat(assignment.isEliminado()).isTrue();
        assertThat(assignment.getEndedAt()).isNotNull();
        assertThat(assignment.getEndedBy()).isEqualTo(actor.getId());
        assertThat(bed.getStatus()).isEqualTo(BedStatus.AVAILABLE);
        verify(audit).record(actor, "BED_ASSIGNMENT_DELETED", "BED_ASSIGNMENT", id,
                Map.of("endedActiveAssignment", true));
    }

    @Test
    void activeAssignmentPreventsBedAndPatientDeletion() {
        Bed bed = new Bed("C-2", "A", "102", "qr-2");
        Patient patient = patient();
        UUID bedId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        BedAssignment assignment = new BedAssignment(bed, patient, UUID.randomUUID());
        when(beds.findByIdAndEliminadoFalse(bedId)).thenReturn(Optional.of(bed));
        when(patients.findByIdAndEliminadoFalse(patientId)).thenReturn(Optional.of(patient));
        when(assignments.findByBedIdAndEndedAtIsNullAndEliminadoFalse(bedId)).thenReturn(Optional.of(assignment));
        when(assignments.findByPatientIdAndEndedAtIsNullAndEliminadoFalse(patientId)).thenReturn(Optional.of(assignment));

        assertThatThrownBy(() -> hospital.deleteBed(bedId, 0, auth))
                .isInstanceOf(DomainException.class).extracting("code").isEqualTo("BED_HAS_ACTIVE_ASSIGNMENT");
        assertThatThrownBy(() -> hospital.deletePatient(patientId, 0, auth))
                .isInstanceOf(DomainException.class).extracting("code").isEqualTo("PATIENT_HAS_ACTIVE_ASSIGNMENT");
        assertThat(bed.isEliminado()).isFalse();
        assertThat(patient.isEliminado()).isFalse();
        verify(currentUsers, never()).require(any());
    }

    @Test
    void deletingUserDisablesIdentityAndPreventsSelfDeletion() {
        KeycloakAdminService keycloak = mock(KeycloakAdminService.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        UserAdministrationService service = new UserAdministrationService(keycloak, users, currentUsers, audit);
        UserAccount actor = actor();
        UserAccount target = new UserAccount("subject-2", "other", "Other", Set.of(Role.MEDICO));
        UUID targetId = UUID.randomUUID();
        ReflectionTestUtils.setField(target, "id", targetId);
        when(currentUsers.require(auth)).thenReturn(actor);
        when(users.findByIdAndEliminadoFalse(targetId)).thenReturn(Optional.of(target));
        when(users.findByIdAndEliminadoFalse(actor.getId())).thenReturn(Optional.of(actor));

        assertThatThrownBy(() -> service.delete(actor.getId(), 0, auth))
                .isInstanceOf(DomainException.class).extracting("code").isEqualTo("SELF_LOCKOUT");
        service.delete(targetId, 0, auth);

        assertThat(target.isEliminado()).isTrue();
        assertThat(target.isEnabled()).isFalse();
        verify(keycloak).update(eq("subject-2"), eq("other"), eq("Other"), eq(false), eq(Set.of(Role.MEDICO)));
    }

    private static Patient patient() {
        return new Patient("DOC-1", "Ana", "Test", LocalDate.of(1990, 1, 1), "F", "Control",
                List.of(), Map.of(), List.of(), List.of(), List.of(), List.of());
    }

    private static UserAccount actor() {
        UserAccount user = new UserAccount("subject-1", "root", "Root", Set.of(Role.ROOT));
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
