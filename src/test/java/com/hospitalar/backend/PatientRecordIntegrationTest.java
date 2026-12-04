package com.hospitalar.backend;

import com.hospitalar.backend.web.PatientRecordController;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.*;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "spring.profiles.active=local",
    "spring.datasource.url=jdbc:h2:mem:recordtest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PatientRecordIntegrationTest {
    @Value("${local.server.port}") int port;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired PatientRecordController controller;
    final HttpClient client=HttpClient.newHttpClient();
    private String token;
    private String token() throws Exception {
        if(token==null) token=json.readTree(client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1/auth/login"))
            .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(
                "{\"username\":\"root.demo\",\"password\":\"RootDemo-2026!\",\"client\":\"WEB\"}")).build(),
            HttpResponse.BodyHandlers.ofByteArray()).body()).get("accessToken").asString();
        return token;
    }
    private HttpResponse<byte[]> call(String method,String path,byte[] bytes,String type) throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1"+path)).timeout(java.time.Duration.ofSeconds(20)).header("Authorization","Bearer "+token());
        if(type!=null) request.header("Content-Type",type);
        return client.send(request.method(method,bytes==null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(bytes)).build(),HttpResponse.BodyHandlers.ofByteArray());
    }
    private JsonNode node(HttpResponse<byte[]> response) throws Exception { return json.readTree(response.body()); }
    private String patient() throws Exception {
        var response=call("POST","/patients",("""
            {"fictionalDocument":"TEST-%s","givenName":"María","familyName":"Álvarez","birthDate":"1980-02-01",
             "sex":"Femenino","admissionReason":"Observación clínica y evaluación","baseConditions":["Hipertensión"],
             "vitalSigns":{"heartRate":"72 lpm"},"dailyEvolution":["Afebril"],"currentTreatment":[],"indications":[],"positiveStudies":[]}
            """).formatted(UUID.randomUUID().toString().replace("-","")).getBytes(StandardCharsets.UTF_8),"application/json");
        assertThat(response.statusCode()).as(new String(response.body(),StandardCharsets.UTF_8)).isEqualTo(201);
        return node(response).get("id").asString();
    }
    private HttpResponse<byte[]> upload(String patient,String name,byte[] content,String category) throws Exception {
        String boundary="hospital-ar-test-boundary";
        var body=new ByteArrayOutputStream();
        body.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"category\"\r\n\r\n"+category+"\r\n--"+boundary+
            "\r\nContent-Disposition: form-data; name=\"file\"; filename=\""+name+"\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(content); body.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));
        return call("POST","/patients/"+patient+"/documents",body.toByteArray(),"multipart/form-data; boundary="+boundary);
    }
    @Test void binaryIsStoredInDatabaseAndCanOnlyBeRetrievedUnderItsPatient() throws Exception {
        String patient=patient();
        byte[] content="Registro clínico íntegro\nDatos de prueba".getBytes(StandardCharsets.UTF_8);
        var uploaded=upload(patient,"registro.txt",content,"CLINICAL_HISTORY");
        assertThat(uploaded.statusCode()).isEqualTo(201);
        String fileId=node(uploaded).get("id").asString();
        assertThat(jdbc.queryForObject("select content from patient_document where id=?",byte[].class,UUID.fromString(fileId))).isEqualTo(content);
        var downloaded=call("GET","/patients/"+patient+"/documents/"+fileId+"/content",null,null);
        assertThat(downloaded.statusCode()).isEqualTo(200); assertThat(downloaded.body()).isEqualTo(content);
        assertThat(downloaded.headers().firstValue("Cache-Control")).contains("no-store");
        var listed=node(call("GET","/patients/"+patient+"/documents",null,null));
        assertThat(listed.get(0).get("content")).isNull();
        assertThat(listed.get(0).get("category").asString()).isEqualTo("CLINICAL_HISTORY");
        String other=patient();
        assertThat(call("GET","/patients/"+other+"/documents/"+fileId+"/content",null,null).statusCode()).isEqualTo(404);
        assertThat(call("DELETE","/patients/"+patient+"?version=0",null,null).statusCode()).isEqualTo(204);
        assertThat(call("GET","/patients/"+patient+"/documents/"+fileId+"/content",null,null).statusCode()).isEqualTo(404);
    }
    @Test void rejectsDisguisedFilesAndMissingUploads() throws Exception {
        String patient=patient();
        assertThat(upload(patient,"fake.pdf","not a PDF".getBytes(),"STUDY").statusCode()).isEqualTo(415);
        assertThat(upload(patient,"empty.txt",new byte[0],"OTHER").statusCode()).isEqualTo(400);
        assertThat(upload(patient,"note.txt","note".getBytes(),"INVALID").statusCode()).isEqualTo(400);
    }
    @Test void historyAndPdfContainCompleteUnicodeTextAcrossPages() throws Exception {
        String patient=patient();
        String body="Observación clínica con información de evolución y tratamiento. ".repeat(210)+"MARCADOR FINAL DE HISTORIA";
        var response=call("POST","/patients/"+patient+"/clinical-history/entries",json.writeValueAsBytes(Map.of("title","Evolución y evaluación","body",body)),"application/json");
        assertThat(response.statusCode()).isEqualTo(201);
        var record=node(call("GET","/patients/"+patient+"/clinical-history",null,null));
        assertThat(record.get("entries").get(0).get("body").asString()).isEqualTo(body);
        assertThat(record.get("entries").get(0).get("authorName").asString()).isNotBlank();
        var pdf=call("GET","/patients/"+patient+"/clinical-history.pdf",null,null);
        assertThat(pdf.statusCode()).isEqualTo(200);
        try(var document=Loader.loadPDF(pdf.body())) {
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
            String text=new PDFTextStripper().getText(document);
            assertThat(text).contains("María Álvarez","Evolución y evaluación","MARCADOR FINAL DE HISTORIA","Página 1 de");
            Path directory=Path.of("target/qa"); Files.createDirectories(directory);
            Files.write(directory.resolve("clinical-history.pdf"),pdf.body());
            PDFRenderer renderer=new PDFRenderer(document);
            for(int i=0;i<document.getNumberOfPages();i++) javax.imageio.ImageIO.write(renderer.renderImageWithDPI(i,90),"png",directory.resolve("history-page-"+(i+1)+".png").toFile());
        }
    }
    @Test void usersWithoutClinicalRolesCannotListPatientDocuments() {
        var context=SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken("viewer","unused",List.of(new SimpleGrantedAuthority("ROLE_OTHER"))));
        SecurityContextHolder.setContext(context);
        try { assertThatThrownBy(() -> controller.list(UUID.randomUUID(),context.getAuthentication())).isInstanceOf(org.springframework.security.access.AccessDeniedException.class); }
        finally { SecurityContextHolder.clearContext(); }
    }
}
