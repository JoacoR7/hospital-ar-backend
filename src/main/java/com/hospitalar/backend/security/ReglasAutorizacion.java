package com.hospitalar.backend.security;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * Autorización por URL, compartida por los perfiles local y de producción. Al agregar un endpoint hay que
 * agregar acá su regla: lo que no figura se rechaza. Las reglas más específicas van primero.
 */
public final class ReglasAutorizacion {
    private static final String ROOT = "ROOT";
    private static final String MEDICO = "MEDICO";
    private static final String ENFERMERO = "ENFERMERO";

    private ReglasAutorizacion() {}

    public static Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry> reglas(
            boolean loginLocal) {
        return auth -> {
            auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                    .requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
            if (loginLocal) {
                auth.requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll();
            }
            auth.requestMatchers(HttpMethod.GET, "/api/v1/me").authenticated()
                    // Administración
                    .requestMatchers("/api/v1/users", "/api/v1/users/**").hasRole(ROOT)
                    .requestMatchers("/api/v1/audit-events", "/api/v1/audit-events/**").hasRole(ROOT)
                    // Camas: todos consultan, sólo ROOT administra y rota QR
                    .requestMatchers(HttpMethod.GET, "/api/v1/beds", "/api/v1/beds/**").hasAnyRole(ROOT, MEDICO, ENFERMERO)
                    .requestMatchers("/api/v1/beds", "/api/v1/beds/**").hasRole(ROOT)
                    // Asignaciones: el equipo médico asigna y finaliza, sólo ROOT elimina
                    .requestMatchers(HttpMethod.DELETE, "/api/v1/bed-assignments/**").hasRole(ROOT)
                    .requestMatchers("/api/v1/bed-assignments", "/api/v1/bed-assignments/**").hasAnyRole(ROOT, MEDICO)
                    // Pacientes y ficha clínica
                    .requestMatchers(HttpMethod.GET, "/api/v1/patients/*/clinical-history.pdf").hasAnyRole(ROOT, MEDICO)
                    .requestMatchers(HttpMethod.POST, "/api/v1/patients/*/documents").hasAnyRole(ROOT, MEDICO)
                    .requestMatchers(HttpMethod.POST, "/api/v1/patients/*/clinical-history/entries").hasAnyRole(ROOT, MEDICO, ENFERMERO)
                    .requestMatchers(HttpMethod.PUT, "/api/v1/patients/*/vital-signs").hasAnyRole(ROOT, MEDICO, ENFERMERO)
                    .requestMatchers(HttpMethod.GET, "/api/v1/patients", "/api/v1/patients/**").hasAnyRole(ROOT, MEDICO, ENFERMERO)
                    .requestMatchers(HttpMethod.POST, "/api/v1/patients").hasAnyRole(ROOT, MEDICO)
                    .requestMatchers(HttpMethod.PUT, "/api/v1/patients/*").hasAnyRole(ROOT, MEDICO)
                    .requestMatchers(HttpMethod.DELETE, "/api/v1/patients/*").hasRole(ROOT)
                    // Escaneo de QR
                    .requestMatchers(HttpMethod.POST, "/api/v1/qr-scans").hasAnyRole(ROOT, MEDICO, ENFERMERO)
                    .anyRequest().denyAll();
        };
    }
}
