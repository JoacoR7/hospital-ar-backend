package com.hospitalar.backend;

import com.hospitalar.backend.config.LocalDataInitializer;
import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.domain.entity.PatientDocument;
import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import com.hospitalar.backend.business.persistence.repository.BedAssignmentRepository;
import com.hospitalar.backend.business.persistence.repository.BedRepository;
import com.hospitalar.backend.business.persistence.repository.ClinicalHistoryEntryRepository;
import com.hospitalar.backend.business.persistence.repository.PatientDocumentRepository;
import com.hospitalar.backend.business.persistence.repository.PatientRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.profiles.active=local",
        "spring.datasource.url=jdbc:h2:mem:initializertest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class LocalDataInitializerTest {
    private static final Map<String, String> OCCUPIED = Map.of(
            "demo-bed-22", "Ana Pérez", "demo-bed-23", "Martín Gómez", "demo-bed-101", "Roberto Díaz",
            "demo-bed-102", "Elena Torres", "demo-bed-201", "Lucía Fernández", "demo-bed-301", "Joaquín Ruiz");

    @Value("${local.server.port}") int port;
    @Autowired ObjectMapper json;
    @Autowired LocalDataInitializer initializer;
    @Autowired BedRepository beds;
    @Autowired PatientRepository patients;
    @Autowired BedAssignmentRepository assignments;
    @Autowired ClinicalHistoryEntryRepository history;
    @Autowired PatientDocumentRepository documents;
    private String token;
    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void loadsBedsInEveryStatusAndDoesNotDuplicateOnRestart() {
        List<Long> before = counts();
        initializer.run(null);
        assertThat(counts()).isEqualTo(before).containsExactly(10L, 8L, 7L, 15L, 8L);
        Map<BedStatus, Long> statuses = beds.findAll().stream()
                .collect(Collectors.groupingBy(Bed::getStatus, Collectors.counting()));
        assertThat(statuses).isEqualTo(Map.of(BedStatus.OCCUPIED, 6L, BedStatus.AVAILABLE, 2L,
                BedStatus.OUT_OF_SERVICE, 1L, BedStatus.DISABLED, 1L));
        assertThat(assignments.findAll().stream().filter(a -> a.getEndedAt() == null)).hasSize(6);
    }

    @Test
    void everyOccupiedBedQrReturnsItsPatientWithCompleteModules() throws Exception {
        for (Map.Entry<String, String> bed : OCCUPIED.entrySet()) {
            HttpResponse<String> response = scan(bed.getKey());
            assertThat(response.statusCode()).as(bed.getKey()).isEqualTo(200);
            JsonNode patient = json.readTree(response.body()).get("patient");
            assertThat(patient.get("displayName").asText()).isEqualTo(bed.getValue());
            assertThat(patient.get("vitalSigns").size()).isEqualTo(5);
            for (String module : List.of("baseConditions", "dailyEvolution", "currentTreatment", "indications",
                    "positiveStudies")) {
                assertThat(patient.get(module).size()).as(bed.getKey() + " " + module).isPositive();
            }
        }
        assertThat(json.readTree(scan("demo-bed-24").body()).get("outcome").asText()).isEqualTo("AVAILABLE");
        assertThat(json.readTree(scan("demo-bed-202").body()).get("outcome").asText()).isEqualTo("OUT_OF_SERVICE");
        assertThat(scan("demo-bed-302").statusCode()).isEqualTo(404);
    }

    @Test
    void attachedDocumentsAreValidFiles() throws Exception {
        Path directory = Path.of("target/qa");
        Files.createDirectories(directory);
        List<PatientDocument> all = documents.findAll();
        assertThat(all).hasSize(8);
        for (PatientDocument document : all) {
            byte[] content = document.getContent();
            switch (document.getMediaType()) {
                case "application/pdf" -> {
                    try (PDDocument pdf = Loader.loadPDF(content)) {
                        assertThat(new PDFTextStripper().getText(pdf)).contains("INFORME DE LABORATORIO", "Conclusión");
                    }
                }
                case "image/png" -> assertThat(ImageIO.read(new ByteArrayInputStream(content))).isNotNull();
                default -> assertThat(new String(content, StandardCharsets.UTF_8)).contains("HC-");
            }
            Files.write(directory.resolve(document.getFileName()), content);
        }
    }

    private List<Long> counts() {
        return List.of(beds.count(), patients.count(), assignments.count(), history.count(), documents.count());
    }

    private String token() throws Exception {
        if (token == null) token = json.readTree(client.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/auth/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"medico.rivas\","
                                + "\"password\":\"MedicoDemo-2026!\",\"client\":\"MOBILE\"}")).build(),
                HttpResponse.BodyHandlers.ofString()).body()).get("accessToken").asText();
        return token;
    }

    private HttpResponse<String> scan(String qr) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/qr-scans"))
                .header("Content-Type", "application/json").header("Authorization", "Bearer " + token())
                .POST(HttpRequest.BodyPublishers.ofString("{\"qrPublicId\":\"hospitalar://bed/" + qr + "\"}"))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
