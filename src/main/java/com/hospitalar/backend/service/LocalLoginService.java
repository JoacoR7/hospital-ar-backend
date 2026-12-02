package com.hospitalar.backend.service;

import com.hospitalar.backend.domain.Role;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.UserAccountRepository;
import com.hospitalar.backend.security.LocalSecurityConfig;
import com.hospitalar.backend.security.UserAuthorities;
import com.hospitalar.backend.web.ApiModels;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Profile("local")
public class LocalLoginService {
    private static final Duration SESSION = Duration.ofHours(8);
    private static final int ATTEMPTS_PER_MINUTE = 10;
    private final UserAccountRepository users;
    private final LocalCredentials credentials;
    private final JwtEncoder encoder;
    private final AuditService audit;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    private record Attempts(Instant minute, int count) {}

    public LocalLoginService(UserAccountRepository users, LocalCredentials credentials, JwtEncoder encoder,
                             AuditService audit) {
        this.users = users; this.credentials = credentials; this.encoder = encoder; this.audit = audit;
    }

    @Transactional
    public ApiModels.LoginResponse login(ApiModels.LoginRequest request) {
        UserAccount user = users.findByUsernameIgnoreCaseAndEliminadoFalse(request.username().trim()).orElse(null);
        if (user != null) requireAttempt(user.getExternalSubject());
        boolean valid = credentials.matches(user == null ? null : user.getExternalSubject(), request.password());
        if (user == null || !valid || !user.isEnabled())
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Usuario o contraseña incorrectos");
        boolean mobile = request.client() == ApiModels.LoginClient.MOBILE;
        if (mobile && Set.of(Role.ROOT).containsAll(user.getRoles()))
            throw new DomainException(HttpStatus.FORBIDDEN, "MOBILE_ROLE_REQUIRED",
                    "La app móvil está disponible para los perfiles Médico y Enfermero");
        attempts.remove(user.getExternalSubject());
        Instant now = Instant.now();
        Instant expiresAt = now.plus(SESSION);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(LocalSecurityConfig.ISSUER)
                .subject(user.getExternalSubject()).issuedAt(now).expiresAt(expiresAt)
                .claim("azp", mobile ? UserAuthorities.MOBILE_CLIENT : "hospital-ar-web")
                .claim("preferred_username", user.getUsername())
                .claim("name", user.getDisplayName()).build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        audit.record(user, "LOGIN", "USER", user.getId(), Map.of("client", request.client().name()));
        return new ApiModels.LoginResponse(token, expiresAt);
    }

    private void requireAttempt(String subject) {
        Instant minute = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        Attempts current = attempts.compute(subject, (key, previous) ->
                previous == null || !previous.minute().equals(minute) ? new Attempts(minute, 1)
                        : new Attempts(minute, previous.count() + 1));
        if (current.count() > ATTEMPTS_PER_MINUTE)
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "LOGIN_RATE_LIMIT",
                    "Demasiados intentos; probá nuevamente en un minuto");
    }
}
