package com.hospitalar.backend.business.logic.service;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Contraseñas del perfil local. La tabla se crea sólo en este perfil para que producción, que delega
 * la identidad en Keycloak, nunca almacene credenciales.
 */
@Component
@Profile("local")
public class LocalCredentials {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private final String unknownUserHash = encoder.encode(UUID.randomUUID().toString());

    public LocalCredentials(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        jdbc.execute("CREATE TABLE IF NOT EXISTS local_credential "
                + "(subject varchar(160) PRIMARY KEY, password_hash varchar(200) NOT NULL)");
    }

    public void save(String subject, String password) {
        jdbc.update("DELETE FROM local_credential WHERE subject = ?", subject);
        jdbc.update("INSERT INTO local_credential (subject, password_hash) VALUES (?, ?)",
                subject, encoder.encode(password));
    }

    public boolean exists(String subject) { return !hashes(subject).isEmpty(); }

    /** Compara siempre contra un hash para que un usuario inexistente demore lo mismo que uno real. */
    public boolean matches(String subject, String password) {
        List<String> hashes = subject == null ? List.of() : hashes(subject);
        boolean valid = encoder.matches(password, hashes.isEmpty() ? unknownUserHash : hashes.getFirst());
        return valid && !hashes.isEmpty();
    }

    private List<String> hashes(String subject) {
        return jdbc.queryForList("SELECT password_hash FROM local_credential WHERE subject = ?", String.class, subject);
    }
}
