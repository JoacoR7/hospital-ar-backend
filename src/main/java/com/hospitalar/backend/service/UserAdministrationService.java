package com.hospitalar.backend.service;

import com.hospitalar.backend.domain.Role;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.UserAccountRepository;
import com.hospitalar.backend.web.ApiModels;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class UserAdministrationService {
    private final KeycloakAdminService keycloak;
    private final UserAccountRepository users;
    private final CurrentUserService currentUsers;
    private final AuditService audit;

    public UserAdministrationService(KeycloakAdminService keycloak, UserAccountRepository users,
                                     CurrentUserService currentUsers, AuditService audit) {
        this.keycloak = keycloak; this.users = users; this.currentUsers = currentUsers; this.audit = audit;
    }

    @Transactional
    public ApiModels.UserResponse create(ApiModels.CreateUserRequest request, Authentication authentication) {
        UserAccount actor = currentUsers.require(authentication);
        Set<Role> roles = Set.copyOf(request.roles());
        String subject = keycloak.create(request.username(), request.displayName(), request.initialPassword(), roles);
        UserAccount created = currentUsers.synchronizeExternal(subject, request.username(), request.displayName(), true, roles);
        audit.record(actor, "USER_CREATED", "USER", created.getId(),
                Map.of("username", created.getUsername(), "roles", roles, "temporaryPassword", true));
        return dto(created);
    }

    @Transactional
    public ApiModels.UserResponse update(UUID id, ApiModels.UpdateUserRequest request, Authentication authentication) {
        UserAccount actor = currentUsers.require(authentication);
        UserAccount target = users.findByIdAndEliminadoFalse(id).orElseThrow(() ->
                new DomainException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Usuario no encontrado"));
        if (target.getVersion() != request.version())
            throw new DomainException(HttpStatus.CONFLICT, "STALE_VERSION", "El usuario fue modificado; recargue antes de continuar");
        if (target.getId().equals(actor.getId()) && (!request.enabled() || !request.roles().contains(Role.ROOT)))
            throw new DomainException(HttpStatus.UNPROCESSABLE_CONTENT, "SELF_LOCKOUT", "No puede deshabilitarse ni quitarse ROOT a sí mismo");
        Set<Role> roles = Set.copyOf(request.roles());
        keycloak.update(target.getExternalSubject(), target.getUsername(), request.displayName(), request.enabled(), roles);
        target.administer(request.displayName(), request.enabled(), roles);
        audit.record(actor, "USER_UPDATED", "USER", target.getId(),
                Map.of("enabled", request.enabled(), "roles", roles));
        return dto(target);
    }

    @Transactional
    public void delete(UUID id, long version, Authentication authentication) {
        UserAccount actor = currentUsers.require(authentication);
        UserAccount target = users.findByIdAndEliminadoFalse(id).orElseThrow(() ->
                new DomainException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Usuario no encontrado"));
        if (target.getVersion() != version)
            throw new DomainException(HttpStatus.CONFLICT, "STALE_VERSION", "El usuario fue modificado; recargue antes de continuar");
        if (target.getId().equals(actor.getId()))
            throw new DomainException(HttpStatus.UNPROCESSABLE_CONTENT, "SELF_LOCKOUT", "No puede eliminar su propio usuario");
        keycloak.update(target.getExternalSubject(), target.getUsername(), target.getDisplayName(), false, target.getRoles());
        target.administer(target.getDisplayName(), false, target.getRoles());
        target.markEliminado();
        audit.record(actor, "USER_DELETED", "USER", id, Map.of("username", target.getUsername()));
    }

    public static ApiModels.UserResponse dto(UserAccount user) {
        return new ApiModels.UserResponse(user.getId(), user.getUsername(), user.getDisplayName(),
                user.isEnabled(), user.getRoles(), user.getVersion());
    }
}
