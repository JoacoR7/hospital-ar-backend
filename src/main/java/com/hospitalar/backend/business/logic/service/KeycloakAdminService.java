package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class KeycloakAdminService {
    private static final Set<String> MANAGED_ROLES = Set.of("ROOT", "MEDICO", "ENFERMERO");
    private final RestClient http;
    private final String realm;
    private final String clientId;
    private final String clientSecret;
    private final boolean localMode;
    private final ObjectProvider<LocalCredentials> localCredentials;

    public KeycloakAdminService(RestClient.Builder builder,
                                @Value("${hospital-ar.keycloak.internal-url}") String baseUrl,
                                @Value("${hospital-ar.keycloak.realm}") String realm,
                                @Value("${hospital-ar.keycloak.admin-client-id}") String clientId,
                                @Value("${hospital-ar.keycloak.admin-client-secret}") String clientSecret,
                                @Value("${hospital-ar.security.local-mode:false}") boolean localMode,
                                ObjectProvider<LocalCredentials> localCredentials) {
        this.http = builder.baseUrl(baseUrl).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.localMode = localMode;
        this.localCredentials = localCredentials;
    }

    public String create(String username, String displayName, String initialPassword, Set<Role> roles) {
        if (localMode) {
            String subject = "local-" + UUID.randomUUID();
            localCredentials.getObject().save(subject, initialPassword);
            return subject;
        }
        try {
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("username", username);
            user.put("firstName", displayName);
            user.put("enabled", true);
            user.put("credentials", List.of(Map.of(
                    "type", "password", "value", initialPassword, "temporary", true)));
            URI location = http.post().uri("/admin/realms/{realm}/users", realm)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .contentType(MediaType.APPLICATION_JSON).body(user)
                    .retrieve().toBodilessEntity().getHeaders().getLocation();
            if (location == null) throw unavailable("Keycloak no devolvió el identificador del usuario");
            String subject = location.getPath().substring(location.getPath().lastIndexOf('/') + 1);
            replaceManagedRoles(subject, roles);
            return subject;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 409)
                throw new ErrorServiceException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "El nombre de usuario ya existe");
            throw unavailable("No fue posible crear la identidad");
        }
    }

    public void update(String subject, String username, String displayName, boolean enabled, Set<Role> roles) {
        if (localMode) return;
        try {
            http.put().uri("/admin/realms/{realm}/users/{subject}", realm, subject)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("username", username, "firstName", displayName, "enabled", enabled))
                    .retrieve().toBodilessEntity();
            replaceManagedRoles(subject, roles);
        } catch (RestClientResponseException ex) {
            throw unavailable("No fue posible actualizar la identidad");
        }
    }

    private void replaceManagedRoles(String subject, Set<Role> roles) {
        List<Map<String, Object>> existing = http.get()
                .uri("/admin/realms/{realm}/users/{subject}/role-mappings/realm", realm, subject)
                .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve()
                .body(new ParameterizedTypeReference<>() {});
        List<Map<String, Object>> removable = existing == null ? List.of() : existing.stream()
                .filter(role -> MANAGED_ROLES.contains(String.valueOf(role.get("name")))).toList();
        if (!removable.isEmpty()) {
            http.method(org.springframework.http.HttpMethod.DELETE)
                    .uri("/admin/realms/{realm}/users/{subject}/role-mappings/realm", realm, subject)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .contentType(MediaType.APPLICATION_JSON).body(removable)
                    .retrieve().toBodilessEntity();
        }
        List<Map<String, Object>> requested = new ArrayList<>();
        for (Role role : roles) requested.add(roleRepresentation(role.name()));
        http.post().uri("/admin/realms/{realm}/users/{subject}/role-mappings/realm", realm, subject)
                .header(HttpHeaders.AUTHORIZATION, bearer())
                .contentType(MediaType.APPLICATION_JSON).body(requested)
                .retrieve().toBodilessEntity();
    }

    private Map<String, Object> roleRepresentation(String role) {
        Map<String, Object> representation = http.get().uri("/admin/realms/{realm}/roles/{role}", realm, role)
                .header(HttpHeaders.AUTHORIZATION, bearer()).retrieve().body(new ParameterizedTypeReference<>() {});
        if (representation == null) throw unavailable("Keycloak no encontró un rol requerido");
        return representation;
    }

    private String bearer() {
        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        Map<String, Object> token = http.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(new ParameterizedTypeReference<>() {});
        Object accessToken = token == null ? null : token.get("access_token");
        if (accessToken == null) throw unavailable("Keycloak no emitió un token administrativo");
        return "Bearer " + accessToken;
    }

    private ErrorServiceException unavailable(String message) {
        return new ErrorServiceException(HttpStatus.BAD_GATEWAY, "IDENTITY_PROVIDER_ERROR", message);
    }
}
