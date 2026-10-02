package com.hospitalar.backend.config;

import com.hospitalar.backend.domain.Bed;
import com.hospitalar.backend.domain.BedAssignment;
import com.hospitalar.backend.domain.Patient;
import com.hospitalar.backend.domain.Role;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.BedAssignmentRepository;
import com.hospitalar.backend.repository.BedRepository;
import com.hospitalar.backend.repository.PatientRepository;
import com.hospitalar.backend.repository.UserAccountRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Profile("local")
public class LocalDemoData implements ApplicationRunner {
    private final UserAccountRepository users;
    private final BedRepository beds;
    private final PatientRepository patients;
    private final BedAssignmentRepository assignments;

    public LocalDemoData(UserAccountRepository users, BedRepository beds, PatientRepository patients,
                         BedAssignmentRepository assignments) {
        this.users = users;
        this.beds = beds;
        this.patients = patients;
        this.assignments = assignments;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UserAccount root = users.findByExternalSubject("local-root")
                .orElseGet(() -> users.save(new UserAccount(
                        "local-root", "local.root", "Usuario local", Set.of(Role.ROOT, Role.MEDICO))));

        if (beds.existsByVisibleCode("BED-22")) return;

        Bed bed = beds.save(new Bed("BED-22", "Clínica médica", "Habitación 22", "demo-bed-22"));
        Patient patient = patients.save(new Patient(
                "DEMO-001", "Ana", "Pérez", LocalDate.of(1982, 5, 14), "F",
                "Paciente ficticia para la demostración de Hospital AR.",
                List.of("Hipertensión controlada"),
                Map.of("heartRate", "76 lpm", "bloodPressure", "120/80 mmHg",
                        "temperature", "36.7 °C", "oxygenSaturation", "98 %",
                        "respiratoryRate", "16 rpm"),
                List.of("Evolución estable"),
                List.of("Tratamiento demostrativo"),
                List.of("Control de signos vitales"),
                List.of("Sin estudios positivos pendientes")));
        assignments.save(new BedAssignment(bed, patient, root.getId()));
        bed.markOccupied();
    }
}
