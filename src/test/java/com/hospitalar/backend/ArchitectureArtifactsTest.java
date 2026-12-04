package com.hospitalar.backend;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureArtifactsTest {
    private static final Path ROOT = Path.of("..").toAbsolutePath().normalize();

    @Test
    void composeAndOpenApiAreValidYamlDocuments() throws Exception {
        Yaml yaml = new Yaml();
        try (Reader compose = Files.newBufferedReader(ROOT.resolve("hospital-ar-infrastructure/compose.yaml"));
             Reader contract = Files.newBufferedReader(ROOT.resolve("hospital-ar-docs/contracts/openapi/hospital-ar-v1.yaml"))) {
            Map<?, ?> composeDocument = yaml.load(compose);
            Map<?, ?> contractDocument = yaml.load(contract);
            assertThat(composeDocument.containsKey("services")).isTrue();
            assertThat(composeDocument.containsKey("volumes")).isTrue();
            assertThat(String.valueOf(contractDocument.get("openapi"))).isEqualTo("3.1.0");
            assertThat(contractDocument.containsKey("paths")).isTrue();
        }
    }

    @Test
    void keycloakRealmContainsRolesClientsAndOnlyFictitiousDemoUsers() throws Exception {
        JsonNode realm = new ObjectMapper().readTree(
                ROOT.resolve("hospital-ar-infrastructure/keycloak/realm-hospital-ar.json").toFile());
        assertThat(realm.path("realm").asString()).isEqualTo("hospital-ar");
        assertThat(realm.path("roles").path("realm").toString()).contains("ROOT", "MEDICO", "ENFERMERO");
        assertThat(realm.path("clients").toString()).contains("hospital-ar-web", "hospital-ar-mobile", "hospital-ar-backend-admin");
        assertThat(realm.path("users").toString()).doesNotContain("@gmail.com", "@hotmail.com");
    }
}
