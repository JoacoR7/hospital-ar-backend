package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.LoginClient;
import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.logic.dto.LoginDTO;
import com.hospitalar.backend.business.logic.dto.LoginResultDTO;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.security.LocalSecurityConfig;
import com.hospitalar.backend.security.UserAuthorities;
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

/** Login propio del perfil local: valida la contraseña y firma un token válido por 8 horas. */
@Service
@Profile("local")
@Transactional(rollbackFor = Exception.class)
public class LocalLoginService {
    private static final Duration SESSION = Duration.ofHours(8);
    private static final int ATTEMPTS_PER_MINUTE = 10;
    private final UserAccountService userAccountService;
    private final LocalCredentials credentials;
    private final JwtEncoder encoder;
    private final AuditEventService auditEventService;
    private final Map<String, Intentos> intentos = new ConcurrentHashMap<>();

    public LocalLoginService(UserAccountService userAccountService, LocalCredentials credentials, JwtEncoder encoder,
                             AuditEventService auditEventService) {
        this.userAccountService = userAccountService;
        this.credentials = credentials;
        this.encoder = encoder;
        this.auditEventService = auditEventService;
    }

    public LoginResultDTO login(LoginDTO dto) {
        UserAccount usuario = userAccountService.buscarPorUsername(dto.getUsername().trim()).orElse(null);
        if (usuario != null) registrarIntento(usuario.getExternalSubject());
        boolean valida = credentials.matches(usuario == null ? null : usuario.getExternalSubject(), dto.getPassword());
        if (usuario == null || !valida || !usuario.isEnabled()) {
            throw new ErrorServiceException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Usuario o contraseña incorrectos");
        }
        boolean movil = dto.getClient() == LoginClient.MOBILE;
        if (movil && Set.of(Role.ROOT).containsAll(usuario.getRoles())) {
            throw new ErrorServiceException(HttpStatus.FORBIDDEN, "MOBILE_ROLE_REQUIRED",
                    "La app móvil está disponible para los perfiles Médico y Enfermero");
        }
        intentos.remove(usuario.getExternalSubject());
        Instant ahora = Instant.now();
        Instant vencimiento = ahora.plus(SESSION);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(LocalSecurityConfig.ISSUER)
                .subject(usuario.getExternalSubject()).issuedAt(ahora).expiresAt(vencimiento)
                .claim("azp", movil ? UserAuthorities.MOBILE_CLIENT : "hospital-ar-web")
                .claim("preferred_username", usuario.getUsername())
                .claim("name", usuario.getDisplayName()).build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        auditEventService.registrar(usuario, "LOGIN", "USER", usuario.getId(), Map.of("client", dto.getClient().name()));
        return LoginResultDTO.builder().accessToken(token).expiresAt(vencimiento).build();
    }

    private void registrarIntento(String subject) {
        Instant minuto = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        Intentos actuales = intentos.compute(subject, (clave, anteriores) ->
                anteriores == null || !anteriores.minuto.equals(minuto) ? new Intentos(minuto, 1)
                        : new Intentos(minuto, anteriores.cantidad + 1));
        if (actuales.cantidad > ATTEMPTS_PER_MINUTE) {
            throw new ErrorServiceException(HttpStatus.TOO_MANY_REQUESTS, "LOGIN_RATE_LIMIT",
                    "Demasiados intentos; probá nuevamente en un minuto");
        }
    }

    private static final class Intentos {
        private final Instant minuto;
        private final int cantidad;

        private Intentos(Instant minuto, int cantidad) {
            this.minuto = minuto;
            this.cantidad = cantidad;
        }
    }
}
