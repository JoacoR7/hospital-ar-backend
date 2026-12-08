package com.hospitalar.backend;

import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.persistence.repository.UserAccountRepository;
import com.hospitalar.backend.security.UserAuthorities;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.profiles.active=local",
        "spring.datasource.url=jdbc:h2:mem:profilestest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AccessProfilesTest {
    private static final String DOCTOR = "medico.rivas";
    private static final String NURSE = "enfermero.luna";
    private static final String ROOT = "root.demo";
    private static final Map<String, String> PASSWORDS = Map.of(DOCTOR, "MedicoDemo-2026!",
            NURSE, "EnfermeroDemo-2026!", ROOT, "RootDemo-2026!");

    @Value("${local.server.port}") int port;
    @Autowired ObjectMapper json;
    @Autowired UserAccountRepository users;
    @Autowired UserAuthorities authorities;
    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void requestsWithoutAValidTokenAreRejected() throws Exception {
        assertThat(call(null, "GET", "/patients", null).statusCode()).isEqualTo(401);
        assertThat(call(null, "POST", "/qr-scans", scanBody()).statusCode()).isEqualTo(401);
        assertThat(call("local-development", "GET", "/me", null).statusCode()).isEqualTo(401);
        String token = token(DOCTOR, "WEB");
        assertThat(call(token.substring(0, token.lastIndexOf('.') + 1) + "AAAA", "GET", "/me", null).statusCode()).isEqualTo(401);
    }

    @Test
    void wrongPasswordAndUnknownUserAreIndistinguishable() throws Exception {
        HttpResponse<String> wrong = login(DOCTOR, "incorrecta", "WEB");
        HttpResponse<String> unknown = login("nadie", "incorrecta", "WEB");
        assertThat(wrong.statusCode()).isEqualTo(401);
        assertThat(unknown.statusCode()).isEqualTo(401);
        assertThat(json.readTree(wrong.body()).get("code").asText()).isEqualTo("INVALID_CREDENTIALS");
        assertThat(json.readTree(wrong.body()).get("detail").asText())
                .isEqualTo(json.readTree(unknown.body()).get("detail").asText());
    }

    @Test
    void repeatedLoginFailuresAreLimited() throws Exception {
        for (int i = 0; i < 25; i++) {
            if (login("medico.sosa", "incorrecta", "WEB").statusCode() == 429) return;
        }
        throw new AssertionError("El login no limitó los intentos");
    }

    @Test
    void mobileAcceptsDoctorsAndNursesButNotRoot() throws Exception {
        assertThat(login(DOCTOR, PASSWORDS.get(DOCTOR), "MOBILE").statusCode()).isEqualTo(200);
        assertThat(login(NURSE, PASSWORDS.get(NURSE), "MOBILE").statusCode()).isEqualTo(200);
        HttpResponse<String> root = login(ROOT, PASSWORDS.get(ROOT), "MOBILE");
        assertThat(root.statusCode()).isEqualTo(403);
        assertThat(json.readTree(root.body()).get("code").asText()).isEqualTo("MOBILE_ROLE_REQUIRED");
        for (String username : PASSWORDS.keySet()) assertThat(token(username, "WEB")).isNotBlank();
    }

    @Test
    void mobileTokensNeverCarryRootEvenWhenTheUserHasIt() {
        users.save(new UserAccount("both-roles", "both.roles", "Ambos", Set.of(Role.ROOT, Role.MEDICO)));
        assertThat(granted("both-roles", UserAuthorities.MOBILE_CLIENT)).containsExactly("ROLE_MEDICO");
        assertThat(granted("both-roles", "hospital-ar-web")).containsExactlyInAnyOrder("ROLE_ROOT", "ROLE_MEDICO");
    }

    @Test
    void profileReportsRoleAndPermissions() throws Exception {
        JsonNode nurse = node(call(token(NURSE, "MOBILE"), "GET", "/me", null));
        assertThat(texts(nurse.get("roles"))).containsExactly("ENFERMERO");
        assertThat(texts(nurse.get("permissions"))).contains("VITAL_SIGNS_WRITE", "CLINICAL_HISTORY_WRITE")
                .doesNotContain("PATIENT_WRITE", "STUDY_READ", "CLINICAL_HISTORY_EXPORT", "ASSIGNMENT_WRITE", "USER_ADMIN");
        JsonNode doctor = node(call(token(DOCTOR, "WEB"), "GET", "/me", null));
        assertThat(texts(doctor.get("permissions"))).contains("PATIENT_WRITE", "STUDY_READ").doesNotContain("USER_ADMIN");
        assertThat(texts(node(call(token(ROOT, "WEB"), "GET", "/me", null)).get("permissions"))).contains("USER_ADMIN");
    }

    @Test
    void scanHidesStudiesFromNursesButKeepsAllergies() throws Exception {
        JsonNode doctor = node(call(token(DOCTOR, "MOBILE"), "POST", "/qr-scans", scanBody())).get("patient");
        assertThat(doctor.get("positiveStudies").size()).isPositive();
        HttpResponse<String> response = call(token(NURSE, "MOBILE"), "POST", "/qr-scans", scanBody());
        JsonNode nurse = node(response).get("patient");
        assertThat(nurse.has("positiveStudies")).isFalse();
        assertThat(texts(nurse.get("baseConditions"))).contains("Alergia a la penicilina");
        assertThat(nurse.get("currentTreatment").size()).isPositive();
        assertThat(node(response).has("patientAdmin")).isFalse();
    }

    @Test
    void everyPatientEndpointHidesStudiesFromNurses() throws Exception {
        String token = token(NURSE, "WEB");
        String list = call(token, "GET", "/patients?size=100", null).body();
        assertThat(list).doesNotContain("positiveStudies");
        String id = patientId("HC-001");
        assertThat(call(token, "GET", "/patients/" + id, null).body()).doesNotContain("positiveStudies");
        assertThat(call(token, "GET", "/patients/" + id + "/clinical-history", null).body()).doesNotContain("positiveStudies");
    }

    @Test
    void nursesOnlySeeNursingNotesAndGeneralFiles() throws Exception {
        String id = patientId("HC-001");
        JsonNode nurse = node(call(token(NURSE, "WEB"), "GET", "/patients/" + id + "/clinical-history", null));
        assertThat(nurse.get("entries")).isNotEmpty()
                .allSatisfy(e -> assertThat(e.get("entryType").asText()).isEqualTo("NURSING"));
        assertThat(nurse.get("documents")).hasSize(1)
                .allSatisfy(d -> assertThat(d.get("category").asText()).isEqualTo("OTHER"));
        assertThat(node(call(token(NURSE, "WEB"), "GET", "/patients/" + id + "/documents", null))).hasSize(1);

        JsonNode doctor = node(call(token(DOCTOR, "WEB"), "GET", "/patients/" + id + "/clinical-history", null));
        assertThat(doctor.get("documents")).hasSize(3);
        assertThat(StreamSupport.stream(doctor.get("entries").spliterator(), false)
                .map(e -> e.get("entryType").asText())).contains("MEDICAL", "NURSING");
        for (JsonNode document : doctor.get("documents")) {
            int expected = document.get("category").asText().equals("OTHER") ? 200 : 403;
            String path = "/patients/" + id + "/documents/" + document.get("id").asText() + "/content";
            assertThat(call(token(NURSE, "WEB"), "GET", path, null).statusCode()).isEqualTo(expected);
            assertThat(call(token(DOCTOR, "WEB"), "GET", path, null).statusCode()).isEqualTo(200);
        }
    }

    @Test
    void nursesCannotUseMedicalOrAdministrativeOperations() throws Exception {
        String token = token(NURSE, "WEB");
        String id = patientId("HC-002");
        String patient = """
                {"fictionalDocument":"X-1","givenName":"A","familyName":"B","birthDate":"1990-01-01","sex":"F","admissionReason":"C","version":0}""";
        String uuid = "00000000-0000-0000-0000-000000000001";
        assertThat(call(token, "POST", "/patients", patient).statusCode()).isEqualTo(403);
        assertThat(call(token, "PUT", "/patients/" + id, patient).statusCode()).isEqualTo(403);
        assertThat(call(token, "DELETE", "/patients/" + id + "?version=0", null).statusCode()).isEqualTo(403);
        assertThat(call(token, "GET", "/patients/" + id + "/clinical-history.pdf", null).statusCode()).isEqualTo(403);
        assertThat(call(token, "POST", "/bed-assignments", "{\"bedId\":\"" + uuid + "\",\"patientId\":\"" + uuid
                + "\",\"bedVersion\":0,\"patientVersion\":0}").statusCode()).isEqualTo(403);
        assertThat(call(token, "POST", "/bed-assignments/" + uuid + "/end", "{\"assignmentVersion\":0}").statusCode()).isEqualTo(403);
        assertThat(call(token, "POST", "/beds/" + uuid + "/qr-rotations", null).statusCode()).isEqualTo(403);
        assertThat(call(token, "GET", "/users", null).statusCode()).isEqualTo(403);
        assertThat(call(token, "GET", "/audit-events", null).statusCode()).isEqualTo(403);
        assertThat(upload(token, id).statusCode()).isEqualTo(403);
        assertThat(upload(token(DOCTOR, "WEB"), id).statusCode()).isEqualTo(201);
    }

    @Test
    void doctorsCannotUseAdministrativeOperations() throws Exception {
        String token = token(DOCTOR, "WEB");
        assertThat(call(token, "GET", "/users", null).statusCode()).isEqualTo(403);
        assertThat(call(token, "GET", "/audit-events", null).statusCode()).isEqualTo(403);
        assertThat(call(token, "POST", "/beds/00000000-0000-0000-0000-000000000001/qr-rotations", null).statusCode()).isEqualTo(403);
        assertThat(call(token, "GET", "/patients/" + patientId("HC-003") + "/clinical-history.pdf", null).statusCode()).isEqualTo(200);
    }

    @Test
    void nursesUpdateOnlyVitalSignsAndSignNursingNotes() throws Exception {
        String token = token(NURSE, "WEB");
        String id = patientId("HC-005");
        JsonNode before = node(call(token(DOCTOR, "WEB"), "GET", "/patients/" + id, null));
        String version = before.get("version").asText();
        HttpResponse<String> updated = call(token, "PUT", "/patients/" + id + "/vital-signs",
                "{\"heartRate\":\"88 lpm\",\"temperature\":\"\",\"version\":" + version + "}");
        assertThat(updated.statusCode()).as(updated.body()).isEqualTo(200);
        assertThat(updated.body()).doesNotContain("positiveStudies");
        JsonNode after = node(call(token(DOCTOR, "WEB"), "GET", "/patients/" + id, null));
        assertThat(after.get("vitalSigns").get("heartRate").asText()).isEqualTo("88 lpm");
        assertThat(after.get("vitalSigns").has("temperature")).isFalse();
        assertThat(after.get("vitalSigns").get("bloodPressure")).isEqualTo(before.get("vitalSigns").get("bloodPressure"));
        assertThat(after.get("positiveStudies")).isEqualTo(before.get("positiveStudies"));
        assertThat(after.get("version")).isEqualTo(node(updated).get("version"));
        assertThat(call(token, "PUT", "/patients/" + id + "/vital-signs", "{\"version\":" + version + "}").statusCode()).isEqualTo(409);

        JsonNode note = node(call(token, "POST", "/patients/" + id + "/clinical-history/entries",
                "{\"title\":\"Control\",\"body\":\"Sin novedades\"}"));
        assertThat(note.get("entryType").asText()).isEqualTo("NURSING");
        assertThat(note.get("authorName").asText()).isEqualTo("Enf. Diego Luna");
        JsonNode medical = node(call(token(DOCTOR, "WEB"), "POST", "/patients/" + id + "/clinical-history/entries",
                "{\"title\":\"Evolución\",\"body\":\"Estable\"}"));
        assertThat(medical.get("entryType").asText()).isEqualTo("MEDICAL");
    }

    @Test
    void usersCreatedByRootCanLogInAndLoseAccessWhenDisabled() throws Exception {
        String root = token(ROOT, "WEB");
        JsonNode created = node(call(root, "POST", "/users",
                "{\"username\":\"enfermero.nuevo\",\"displayName\":\"Nuevo\",\"initialPassword\":\"ClaveDePrueba-1\",\"roles\":[\"ENFERMERO\"]}"));
        HttpResponse<String> login = login("enfermero.nuevo", "ClaveDePrueba-1", "MOBILE");
        assertThat(login.statusCode()).isEqualTo(200);
        String token = node(login).get("accessToken").asText();
        assertThat(call(token, "GET", "/patients", null).statusCode()).isEqualTo(200);
        assertThat(call(root, "PUT", "/users/" + created.get("id").asText(),
                "{\"displayName\":\"Nuevo\",\"enabled\":false,\"roles\":[\"ENFERMERO\"],\"version\":0}").statusCode()).isEqualTo(200);
        assertThat(call(token, "GET", "/patients", null).statusCode()).isEqualTo(403);
        assertThat(login("enfermero.nuevo", "ClaveDePrueba-1", "MOBILE").statusCode()).isEqualTo(401);
    }

    private List<String> granted(String subject, String clientId) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").subject(subject).claim("azp", clientId)
                .claim("preferred_username", subject).build();
        return authorities.convert(jwt).getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }

    private String scanBody() { return "{\"qrPublicId\":\"hospitalar://bed/demo-bed-22\"}"; }

    private String patientId(String document) throws Exception {
        for (JsonNode patient : node(call(token(DOCTOR, "WEB"), "GET", "/patients?size=100", null)).get("content")) {
            if (patient.get("fictionalDocument").asText().equals(document)) return patient.get("id").asText();
        }
        throw new AssertionError(document);
    }

    private List<String> texts(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.asText()));
        return values;
    }

    private JsonNode node(HttpResponse<String> response) {
        assertThat(response.statusCode()).as(response.body()).isBetween(200, 299);
        return json.readTree(response.body());
    }

    private String token(String username, String clientType) throws Exception {
        return node(login(username, PASSWORDS.get(username), clientType)).get("accessToken").asText();
    }

    private HttpResponse<String> login(String username, String password, String clientType) throws Exception {
        return call(null, "POST", "/auth/login", "{\"username\":\"" + username + "\",\"password\":\"" + password
                + "\",\"client\":\"" + clientType + "\"}");
    }

    private HttpResponse<String> upload(String token, String patientId) throws Exception {
        String body = "--limite\r\nContent-Disposition: form-data; name=\"file\"; filename=\"nota.txt\"\r\n\r\nNota\r\n--limite--\r\n";
        return client.send(request(token, "/patients/" + patientId + "/documents")
                .header("Content-Type", "multipart/form-data; boundary=limite")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> call(String token, String method, String path, String body) throws Exception {
        return client.send(request(token, path).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String token, String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1" + path));
        return token == null ? request : request.header("Authorization", "Bearer " + token);
    }
}
