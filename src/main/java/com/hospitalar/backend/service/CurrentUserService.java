package com.hospitalar.backend.service;

import com.hospitalar.backend.domain.Role;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.UserAccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CurrentUserService {
    private final UserAccountRepository users;

    public CurrentUserService(UserAccountRepository users) { this.users = users; }

    @Transactional
    public UserAccount require(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwt)) {
            throw new DomainException(org.springframework.http.HttpStatus.UNAUTHORIZED, "AUTH_REQUIRED", "Autenticación requerida");
        }
        String subject = jwt.getToken().getSubject();
        String username = value(jwt, "preferred_username", subject);
        String displayName = value(jwt, "name", username);
        Set<Role> roles = authentication.getAuthorities().stream()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                .filter(v -> v.equals("ROOT") || v.equals("MEDICO"))
                .map(Role::valueOf)
                .collect(Collectors.toSet());
        UserAccount user = users.findByExternalSubject(subject).orElse(null);
        if (user == null) user = new UserAccount(subject, username, displayName, roles);
        else {
            if (!user.isEnabled() || user.isEliminado())
                throw new DomainException(org.springframework.http.HttpStatus.FORBIDDEN, "USER_DISABLED", "Usuario deshabilitado");
            user.synchronizeProfile(username, displayName);
        }
        return users.save(user);
    }

    @Transactional
    public UserAccount synchronizeExternal(String subject, String username, String displayName,
                                           boolean enabled, Set<Role> roles) {
        UserAccount user = users.findByExternalSubject(subject)
                .orElseGet(() -> new UserAccount(subject, username, displayName, roles));
        if (user.isEliminado())
            throw new DomainException(org.springframework.http.HttpStatus.CONFLICT, "USER_DELETED", "El usuario fue eliminado");
        user.synchronize(username, displayName, roles);
        user.administer(displayName, enabled, roles);
        return users.save(user);
    }

    private String value(JwtAuthenticationToken jwt, String claim, String fallback) {
        String value = jwt.getToken().getClaimAsString(claim);
        return value == null || value.isBlank() ? fallback : value;
    }
}
