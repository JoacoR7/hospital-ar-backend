package com.hospitalar.backend.config;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.domain.entity.BedAssignment;
import com.hospitalar.backend.business.domain.entity.ClinicalHistoryEntry;
import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.domain.entity.PatientDocument;
import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import com.hospitalar.backend.business.domain.enumeration.DocumentCategory;
import com.hospitalar.backend.business.domain.enumeration.HistoryEntryType;
import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.logic.service.BedAssignmentService;
import com.hospitalar.backend.business.logic.service.BedService;
import com.hospitalar.backend.business.logic.service.ClinicalHistoryEntryService;
import com.hospitalar.backend.business.logic.service.LocalCredentials;
import com.hospitalar.backend.business.logic.service.PatientDocumentService;
import com.hospitalar.backend.business.logic.service.PatientService;
import com.hospitalar.backend.business.logic.service.UserAccountService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Carga los usuarios de prueba que falten y, si la base está vacía, los datos ficticios del perfil local.
 * Los identificadores QR son fijos para que los códigos impresos sirvan aunque se recree la base; son
 * predecibles, por lo que nunca deben usarse fuera de este perfil.
 */
@Component
@Profile("local")
public class LocalDataInitializer implements ApplicationRunner {
    private static final String DOCTOR_PASSWORD = "MedicoDemo-2026!";
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("America/Argentina/Buenos_Aires"));

    private final UserAccountService userAccountService;
    private final BedService bedService;
    private final PatientService patientService;
    private final BedAssignmentService bedAssignmentService;
    private final ClinicalHistoryEntryService clinicalHistoryEntryService;
    private final PatientDocumentService patientDocumentService;
    private final LocalCredentials credentials;

    public LocalDataInitializer(UserAccountService userAccountService, BedService bedService,
                                PatientService patientService, BedAssignmentService bedAssignmentService,
                                ClinicalHistoryEntryService clinicalHistoryEntryService,
                                PatientDocumentService patientDocumentService, LocalCredentials credentials) {
        this.userAccountService = userAccountService;
        this.bedService = bedService;
        this.patientService = patientService;
        this.bedAssignmentService = bedAssignmentService;
        this.clinicalHistoryEntryService = clinicalHistoryEntryService;
        this.patientDocumentService = patientDocumentService;
        this.credentials = credentials;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UserAccount root = user("local-root", "root.demo", "Administrador", Role.ROOT, "RootDemo-2026!");
        UserAccount rivas = user("local-rivas", "medico.rivas", "Dra. Laura Rivas", Role.MEDICO, DOCTOR_PASSWORD);
        UserAccount molina = user("local-molina", "medico.molina", "Dr. Pablo Molina", Role.MEDICO, DOCTOR_PASSWORD);
        UserAccount sosa = user("local-sosa", "medico.sosa", "Dra. Carla Sosa", Role.MEDICO, DOCTOR_PASSWORD);
        UserAccount luna = user("local-luna", "enfermero.luna", "Enf. Diego Luna", Role.ENFERMERO,
                "EnfermeroDemo-2026!");
        if (bedService.contarTodas() > 0 || patientService.contarTodas() > 0) return;

        Instant now = Instant.now();
        Bed bed22 = bed("BED-22", "Clínica médica", "22");
        Bed bed23 = bed("BED-23", "Clínica médica", "23");
        Bed bed24 = bed("BED-24", "Clínica médica", "24");
        Bed bed101 = bed("BED-101", "Cardiología", "101");
        Bed bed102 = bed("BED-102", "Cardiología", "102");
        bed("BED-103", "Cardiología", "103");
        Bed bed201 = bed("BED-201", "Terapia intensiva", "201");
        status(bed("BED-202", "Terapia intensiva", "202"), BedStatus.OUT_OF_SERVICE);
        Bed bed301 = bed("BED-301", "Traumatología", "301");
        status(bed("BED-302", "Traumatología", "302"), BedStatus.DISABLED);

        anaPerez(bed22, rivas, luna, now);
        martinGomez(bed23, molina, now);
        robertoDiaz(bed101, sosa, now);
        elenaTorres(bed102, sosa, luna, now);
        luciaFernandez(bed201, molina, now);
        joaquinRuiz(bed301, sosa, luna, now);
        patientsWithoutBed(bed24, root, now);
    }

    private void anaPerez(Bed bed, UserAccount rivas, UserAccount luna, Instant now) {
        Patient patient = patient("HC-001", "Ana", "Pérez", LocalDate.of(1982, 5, 14), "Femenino",
                "Crisis hipertensiva con cefalea intensa y visión borrosa. Ingresa para control y ajuste del tratamiento.",
                List.of("Hipertensión arterial", "Diabetes tipo 2", "Alergia a la penicilina"),
                vitals("76 lpm", "130/80 mmHg", "36.7 °C", "98 %", "16 rpm"),
                List.of("Hoy: sin cefalea, descansó bien. Presión arterial dentro del objetivo.",
                        "Ayer: cefalea leve que cede con analgésico. Presión arterial máxima 150/90 mmHg.",
                        "Ingreso: presión arterial 200/115 mmHg, lúcida, sin déficit neurológico."),
                List.of("Enalapril 10 mg cada 12 horas", "Amlodipina 5 mg por día", "Metformina 850 mg con las comidas",
                        "Paracetamol 500 mg si hay dolor"),
                List.of("Control de presión arterial cada 4 horas", "Dieta hiposódica para diabetes",
                        "Glucemia capilar antes de cada comida", "No administrar penicilina ni derivados",
                        "Avisar si la presión supera 160/100 mmHg"),
                List.of("Glucemia en ayunas elevada: 148 mg/dL", "Hemoglobina glicosilada elevada: 7.4 %",
                        "Electrocardiograma: ritmo sinusal, sin signos de isquemia"));
        assign(bed, patient, rivas, daysAgo(now, 3));
        entry(patient, rivas, daysAgo(now, 3), "Ingreso a clínica médica",
                "Paciente que consulta por cefalea intensa y visión borrosa. Presión arterial 200/115 mmHg. "
                        + "Sin déficit neurológico. Se inicia tratamiento antihipertensivo y se solicita laboratorio.");
        entry(patient, rivas, daysAgo(now, 2), "Resultado de laboratorio",
                "Función renal conservada. Glucemia y hemoglobina glicosilada elevadas. Se ajusta metformina.");
        entry(patient, luna, daysAgo(now, 1), "Control de enfermería",
                "Acepta dieta y medicación. Se refuerzan pautas de automonitoreo de presión y glucemia.");
        entry(patient, rivas, now.minus(Duration.ofHours(2)), "Evolución diaria",
                "Estable, sin síntomas. Si mantiene los valores actuales se evalúa el alta en 24 horas.");
        String date = DAY.format(daysAgo(now, 2));
        document(patient, rivas, "laboratorio-ana-perez.pdf", "application/pdf", DocumentCategory.STUDY,
                "Laboratorio de ingreso", DemoDocuments.laboratory("Ana Pérez · HC-001", date, List.of(
                        new DemoDocuments.Result("Glucemia en ayunas", "148 mg/dL", "70 - 100 mg/dL"),
                        new DemoDocuments.Result("Hemoglobina glicosilada", "7.4 %", "Menor a 5.7 %"),
                        new DemoDocuments.Result("Creatinina", "0.9 mg/dL", "0.6 - 1.1 mg/dL"),
                        new DemoDocuments.Result("Potasio", "4.2 mEq/L", "3.5 - 5.0 mEq/L"),
                        new DemoDocuments.Result("Hemoglobina", "13.4 g/dL", "12.0 - 16.0 g/dL")),
                        "Glucemia y hemoglobina glicosilada elevadas. Función renal conservada."));
        document(patient, rivas, "ecg-ana-perez.png", "image/png", DocumentCategory.STUDY,
                "Electrocardiograma de control: ritmo sinusal",
                DemoDocuments.electrocardiogram("Ana Pérez · HC-001", date, 76, false));
        document(patient, luna, "pautas-de-cuidado.txt", "text/plain", DocumentCategory.OTHER,
                "Pautas de cuidado entregadas a la paciente", ("""
                        Pautas de cuidado - Ana Pérez (HC-001)

                        - Registrar la presión arterial dos veces por día.
                        - Mantener una dieta baja en sal y sin azúcares agregados.
                        - Tomar la medicación en los horarios indicados.
                        - Informar siempre la alergia a la penicilina.
                        - Consultar si hay dolor de cabeza intenso o visión borrosa.
                        """).getBytes(StandardCharsets.UTF_8));
    }

    private void martinGomez(Bed bed, UserAccount molina, Instant now) {
        Patient patient = patient("HC-002", "Martín", "Gómez", LocalDate.of(1967, 11, 2), "Masculino",
                "Neumonía adquirida en la comunidad con fiebre, tos productiva y dificultad respiratoria.",
                List.of("EPOC moderada", "Extabaquista"),
                vitals("92 lpm", "118/74 mmHg", "37.8 °C", "94 %", "20 rpm"),
                List.of("Hoy: febrícula, mejor mecánica respiratoria. Saturación de 94 % con cánula nasal a 2 L/min.",
                        "Ayer: fiebre de 38.6 °C, tos productiva. Buena respuesta a nebulizaciones."),
                List.of("Ceftriaxona 1 g intravenosa por día", "Claritromicina 500 mg cada 12 horas",
                        "Salbutamol e ipratropio nebulizados cada 6 horas"),
                List.of("Oxígeno por cánula nasal a 2 L/min", "Objetivo de saturación: 90 % a 94 %",
                        "Kinesioterapia respiratoria dos veces por día", "Hidratación oral abundante"),
                List.of("Radiografía de tórax: consolidación basal derecha",
                        "Proteína C reactiva elevada: 124 mg/L", "Leucocitos elevados: 15.800 /mm³"));
        assign(bed, patient, molina, daysAgo(now, 2));
        entry(patient, molina, daysAgo(now, 2), "Ingreso por neumonía",
                "Fiebre de 48 horas y disnea. Rales en base derecha. Se inicia antibiótico y oxigenoterapia.");
        entry(patient, molina, now.minus(Duration.ofHours(4)), "Evolución diaria",
                "Mejoría clínica. Continúa antibiótico intravenoso y se reduce el aporte de oxígeno.");
        document(patient, molina, "laboratorio-martin-gomez.pdf", "application/pdf", DocumentCategory.STUDY,
                "Laboratorio de ingreso", DemoDocuments.laboratory("Martín Gómez · HC-002", DAY.format(daysAgo(now, 2)),
                        List.of(new DemoDocuments.Result("Leucocitos", "15.800 /mm³", "4.000 - 10.000 /mm³"),
                                new DemoDocuments.Result("Proteína C reactiva", "124 mg/L", "Menor a 5 mg/L"),
                                new DemoDocuments.Result("Creatinina", "1.0 mg/dL", "0.7 - 1.3 mg/dL"),
                                new DemoDocuments.Result("Hemoglobina", "14.1 g/dL", "13.5 - 17.5 g/dL")),
                        "Parámetros inflamatorios elevados, compatibles con proceso infeccioso."));
    }

    private void robertoDiaz(Bed bed, UserAccount sosa, Instant now) {
        Patient patient = patient("HC-003", "Roberto", "Díaz", LocalDate.of(1955, 3, 27), "Masculino",
                "Fibrilación auricular de reciente comienzo con palpitaciones y cansancio de 24 horas de evolución.",
                List.of("Hipertensión arterial", "Dislipemia", "Sobrepeso"),
                vitals("104 lpm", "136/84 mmHg", "36.4 °C", "97 %", "18 rpm"),
                List.of("Hoy: frecuencia cardíaca controlada, sin palpitaciones en reposo.",
                        "Ingreso: frecuencia cardíaca de 138 lpm, ritmo irregular, hemodinámicamente estable."),
                List.of("Bisoprolol 2.5 mg por día", "Apixabán 5 mg cada 12 horas", "Atorvastatina 40 mg por la noche"),
                List.of("Monitoreo cardíaco continuo", "Reposo relativo", "Vigilar signos de sangrado",
                        "Ecocardiograma programado"),
                List.of("Electrocardiograma: fibrilación auricular", "Colesterol LDL elevado: 158 mg/dL"));
        assign(bed, patient, sosa, daysAgo(now, 1));
        entry(patient, sosa, daysAgo(now, 1), "Ingreso a cardiología",
                "Palpitaciones de 24 horas. ECG con fibrilación auricular. Se controla frecuencia y se anticoagula.");
        entry(patient, sosa, now.minus(Duration.ofHours(3)), "Evolución diaria",
                "Asintomático en reposo. Se aguarda ecocardiograma para definir la estrategia de control del ritmo.");
        document(patient, sosa, "ecg-roberto-diaz.png", "image/png", DocumentCategory.STUDY,
                "Electrocardiograma de ingreso: fibrilación auricular",
                DemoDocuments.electrocardiogram("Roberto Díaz · HC-003", DAY.format(daysAgo(now, 1)), 104, true));
    }

    private void elenaTorres(Bed bed, UserAccount sosa, UserAccount luna, Instant now) {
        Patient patient = patient("HC-004", "Elena", "Torres", LocalDate.of(1948, 8, 19), "Femenino",
                "Insuficiencia cardíaca descompensada con disnea progresiva y edemas en miembros inferiores.",
                List.of("Insuficiencia cardíaca", "Enfermedad renal crónica", "Hipotiroidismo"),
                vitals("84 lpm", "112/70 mmHg", "36.2 °C", "95 %", "19 rpm"),
                List.of("Hoy: descenso de 1.2 kg respecto de ayer, menos edemas. Duerme con una almohada.",
                        "Ayer: balance hídrico negativo, mejoría de la disnea.",
                        "Ingreso: disnea en reposo y edemas hasta las rodillas."),
                List.of("Furosemida 40 mg intravenosa cada 12 horas", "Carvedilol 6.25 mg cada 12 horas",
                        "Levotiroxina 75 mcg en ayunas"),
                List.of("Peso diario en ayunas", "Balance hídrico estricto", "Restricción de líquidos a 1.5 L por día",
                        "Cabecera a 45 grados", "Control de función renal y potasio cada 24 horas"),
                List.of("NT-proBNP elevado: 4.200 pg/mL", "Creatinina elevada: 1.6 mg/dL",
                        "Radiografía de tórax: redistribución de flujo"));
        assign(bed, patient, sosa, daysAgo(now, 5));
        entry(patient, sosa, daysAgo(now, 5), "Ingreso a cardiología",
                "Disnea en reposo y edemas. Se inicia diurético intravenoso con control de función renal.");
        entry(patient, sosa, daysAgo(now, 2), "Ajuste de tratamiento",
                "Buena respuesta diurética. Función renal estable. Se mantiene el esquema actual.");
        entry(patient, luna, now.minus(Duration.ofHours(5)), "Control de enfermería",
                "Peso 68.4 kg. Diuresis conservada. Camina hasta el baño con asistencia.");
        document(patient, sosa, "laboratorio-elena-torres.pdf", "application/pdf", DocumentCategory.STUDY,
                "Laboratorio de control", DemoDocuments.laboratory("Elena Torres · HC-004", DAY.format(daysAgo(now, 2)),
                        List.of(new DemoDocuments.Result("NT-proBNP", "4.200 pg/mL", "Menor a 450 pg/mL"),
                                new DemoDocuments.Result("Creatinina", "1.6 mg/dL", "0.6 - 1.1 mg/dL"),
                                new DemoDocuments.Result("Potasio", "4.6 mEq/L", "3.5 - 5.0 mEq/L"),
                                new DemoDocuments.Result("Sodio", "136 mEq/L", "135 - 145 mEq/L")),
                        "Congestión en descenso. Función renal sin cambios respecto del ingreso."));
    }

    private void luciaFernandez(Bed bed, UserAccount molina, Instant now) {
        Patient patient = patient("HC-005", "Lucía", "Fernández", LocalDate.of(1990, 1, 8), "Femenino",
                "Sepsis de origen urinario. Requiere monitoreo continuo y antibiótico intravenoso.",
                List.of("Litiasis renal"),
                vitals("108 lpm", "102/62 mmHg", "38.1 °C", "96 %", "22 rpm"),
                List.of("Hoy: sin vasopresores desde hace 12 horas, diuresis conservada.",
                        "Ayer: hipotensión que responde a fluidos y noradrenalina en dosis bajas."),
                List.of("Piperacilina-tazobactam 4.5 g intravenoso cada 6 horas", "Solución fisiológica 80 mL por hora",
                        "Paracetamol 1 g intravenoso si hay fiebre"),
                List.of("Control de signos vitales cada hora", "Diuresis horaria", "Lactato cada 6 horas",
                        "Repetir hemocultivos si hay fiebre"),
                List.of("Urocultivo: Escherichia coli", "Lactato elevado: 2.6 mmol/L",
                        "Ecografía renal: dilatación leve derecha"));
        assign(bed, patient, molina, daysAgo(now, 2));
        entry(patient, molina, daysAgo(now, 2), "Ingreso a terapia intensiva",
                "Hipotensión y fiebre. Se toman cultivos, se inicia antibiótico y reposición de volumen.");
        entry(patient, molina, now.minus(Duration.ofHours(1)), "Evolución diaria",
                "Mejoría hemodinámica. Lactato en descenso. Continúa el antibiótico según el urocultivo.");
        document(patient, molina, "laboratorio-lucia-fernandez.pdf", "application/pdf", DocumentCategory.STUDY,
                "Laboratorio de terapia intensiva", DemoDocuments.laboratory("Lucía Fernández · HC-005",
                        DAY.format(daysAgo(now, 1)),
                        List.of(new DemoDocuments.Result("Lactato", "2.6 mmol/L", "0.5 - 2.0 mmol/L"),
                                new DemoDocuments.Result("Leucocitos", "18.200 /mm³", "4.000 - 10.000 /mm³"),
                                new DemoDocuments.Result("Creatinina", "1.2 mg/dL", "0.6 - 1.1 mg/dL"),
                                new DemoDocuments.Result("Plaquetas", "168.000 /mm³", "150.000 - 400.000 /mm³")),
                        "Lactato en descenso. Continúa el control evolutivo."));
    }

    private void joaquinRuiz(Bed bed, UserAccount sosa, UserAccount luna, Instant now) {
        Patient patient = patient("HC-006", "Joaquín", "Ruiz", LocalDate.of(2001, 9, 12), "Masculino",
                "Fractura de tibia izquierda por accidente en bicicleta. Cursa posoperatorio de osteosíntesis.",
                List.of("Sin antecedentes patológicos relevantes"),
                vitals("72 lpm", "116/70 mmHg", "36.6 °C", "99 %", "14 rpm"),
                List.of("Hoy: dolor 3/10, buena movilidad y sensibilidad del pie.",
                        "Ayer: cirugía sin complicaciones."),
                List.of("Ketorolac 30 mg intravenoso cada 8 horas", "Enoxaparina 40 mg por día",
                        "Cefazolina 1 g intravenosa, última dosis"),
                List.of("Pierna elevada", "Sin apoyo del miembro izquierdo", "Control neurovascular cada 6 horas",
                        "Kinesioterapia motora"),
                List.of("Radiografía: fractura diafisaria de tibia izquierda con material de osteosíntesis"));
        assign(bed, patient, sosa, daysAgo(now, 1));
        entry(patient, sosa, daysAgo(now, 1), "Parte quirúrgico",
                "Osteosíntesis de tibia izquierda sin complicaciones. Pasa a sala en buen estado general.");
        entry(patient, luna, now.minus(Duration.ofHours(3)), "Control de enfermería",
                "Herida limpia y seca. Pulsos presentes. Dolor controlado con analgesia indicada.");
        document(patient, luna, "indicaciones-posoperatorias.txt", "text/plain",
                DocumentCategory.OTHER, "Indicaciones posoperatorias", ("""
                        Indicaciones posoperatorias - Joaquín Ruiz (HC-006)

                        - Mantener la pierna elevada en reposo.
                        - No apoyar el miembro izquierdo.
                        - Avisar si hay hormigueo, frialdad o dolor intenso en el pie.
                        """).getBytes(StandardCharsets.UTF_8));
    }

    /** Pacientes sin cama para asignar durante la presentación; una conserva una internación finalizada. */
    private void patientsWithoutBed(Bed previousBed, UserAccount root, Instant now) {
        Patient previous = patient("HC-007", "Sofía", "Herrera", LocalDate.of(1975, 6, 30), "Femenino",
                "Control posterior a cirugía de rodilla. En espera de cama para nueva evaluación.",
                List.of("Artrosis de rodilla"),
                vitals("70 lpm", "122/78 mmHg", "36.5 °C", "99 %", "15 rpm"),
                List.of("Hoy: deambula con andador, dolor leve."),
                List.of("Ibuprofeno 400 mg cada 8 horas", "Enoxaparina 40 mg por día"),
                List.of("Kinesioterapia diaria", "Control de la herida"),
                List.of());
        BedAssignment finished = new BedAssignment(previousBed, previous, root.getId(), daysAgo(now, 9));
        finished.setEndedAt(Instant.now());
        finished.setEndedBy(root.getId());
        finished.setEndReason("Alta médica");
        bedAssignmentService.guardarEntidad(finished);

        patient("HC-008", "Tomás", "Acosta", LocalDate.of(1988, 12, 5), "Masculino",
                "Dolor abdominal en estudio. En espera de asignación de cama.",
                List.of("Gastritis crónica"),
                vitals("80 lpm", "124/80 mmHg", "37.0 °C", "98 %", "16 rpm"),
                List.of("Hoy: dolor leve en epigastrio, tolera líquidos."),
                List.of("Omeprazol 40 mg por día"),
                List.of("Ayuno hasta completar los estudios", "Ecografía abdominal"),
                List.of());
    }

    private Bed bed(String code, String sector, String room) {
        return bedService.guardarEntidad(new Bed(code, sector, room, "demo-" + code.toLowerCase(Locale.ROOT)));
    }

    private void status(Bed bed, BedStatus status) {
        bed.setStatus(status);
    }

    private Patient patient(String document, String givenName, String familyName, LocalDate birthDate, String sex,
                            String reason, List<String> conditions, Map<String, String> vitals, List<String> evolution,
                            List<String> treatment, List<String> indications, List<String> studies) {
        Patient patient = new Patient();
        patient.setFictionalDocument(document);
        patient.setGivenName(givenName);
        patient.setFamilyName(familyName);
        patient.setBirthDate(birthDate);
        patient.setSex(sex);
        patient.setAdmissionReason(reason);
        patient.setBaseConditions(conditions);
        patient.setVitalSigns(vitals);
        patient.setDailyEvolution(evolution);
        patient.setCurrentTreatment(treatment);
        patient.setIndications(indications);
        patient.setPositiveStudies(studies);
        return patientService.guardarEntidad(patient);
    }

    private Map<String, String> vitals(String heartRate, String pressure, String temperature, String saturation,
                                       String respiratoryRate) {
        return Map.of("heartRate", heartRate, "bloodPressure", pressure, "temperature", temperature,
                "oxygenSaturation", saturation, "respiratoryRate", respiratoryRate);
    }

    private void assign(Bed bed, Patient patient, UserAccount doctor, Instant startedAt) {
        bed.setStatus(BedStatus.OCCUPIED);
        bedAssignmentService.guardarEntidad(new BedAssignment(bed, patient, doctor.getId(), startedAt));
    }

    private void entry(Patient patient, UserAccount author, Instant date, String title, String body) {
        HistoryEntryType type = author.getRoles().contains(Role.ENFERMERO)
                ? HistoryEntryType.NURSING : HistoryEntryType.MEDICAL;
        ClinicalHistoryEntry entry = new ClinicalHistoryEntry();
        entry.setPatient(patient);
        entry.setTitle(title);
        entry.setBody(body);
        entry.setOccurredAt(date);
        entry.setAuthorId(author.getId());
        entry.setAuthorName(author.getDisplayName());
        entry.setEntryType(type);
        clinicalHistoryEntryService.guardarEntidad(entry);
    }

    private void document(Patient patient, UserAccount author, String name, String mediaType,
                          DocumentCategory category, String description, byte[] content) {
        PatientDocument document = new PatientDocument();
        document.setPatient(patient);
        document.setFileName(name);
        document.setMediaType(mediaType);
        document.setCategory(category);
        document.setDescription(description);
        document.setUploadedBy(author.getId());
        document.setUploadedByName(author.getDisplayName());
        document.setContent(content);
        document.setSizeBytes(content.length);
        patientDocumentService.guardarEntidad(document);
    }

    private UserAccount user(String subject, String username, String displayName, Role role, String password) {
        UserAccount user = userAccountService.buscarPorSubject(subject)
                .orElseGet(() -> userAccountService.guardarEntidad(new UserAccount(subject, username, displayName, Set.of(role))));
        if (!credentials.exists(subject)) credentials.save(subject, password);
        return user;
    }

    private Instant daysAgo(Instant now, int days) {
        return now.minus(Duration.ofDays(days));
    }
}
