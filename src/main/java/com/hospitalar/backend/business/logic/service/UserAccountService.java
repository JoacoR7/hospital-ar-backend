package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.logic.dto.ProfileDTO;
import com.hospitalar.backend.business.logic.dto.UserAccountDTO;
import com.hospitalar.backend.business.logic.dto.adapter.UserAccountAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.persistence.repository.UserAccountRepository;
import com.hospitalar.backend.security.ClinicalAccess;
import com.hospitalar.backend.security.UserAuthorities;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional(rollbackFor = Exception.class)
public class UserAccountService extends BaseService<UserAccount, UserAccountDTO> {
    private final KeycloakAdminService keycloakAdminService;
    private final AuditEventService auditEventService;

    public UserAccountService(UserAccountRepository repository, UserAccountAdapter adaptador,
                              KeycloakAdminService keycloakAdminService, AuditEventService auditEventService) {
        super(repository, adaptador);
        this.keycloakAdminService = keycloakAdminService;
        this.auditEventService = auditEventService;
    }

    /** Usuario de la request actual. Lo crea o actualiza con los datos del token y rechaza los deshabilitados. */
    public UserAccount usuarioActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt)) {
            throw new ErrorServiceException(HttpStatus.UNAUTHORIZED, "AUTH_REQUIRED", "Autenticación requerida");
        }
        String subject = jwt.getToken().getSubject();
        String username = claim(jwt, "preferred_username", subject);
        String displayName = claim(jwt, "name", username);
        UserAccount usuario = ((UserAccountRepository) repository).findByExternalSubject(subject).orElse(null);
        if (usuario == null) {
            usuario = new UserAccount(subject, username, displayName, UserAuthorities.tokenRoles(jwt.getToken()));
        } else {
            if (!usuario.isEnabled() || usuario.isEliminado()) {
                throw new ErrorServiceException(HttpStatus.FORBIDDEN, "USER_DISABLED", "Usuario deshabilitado");
            }
            usuario.setUsername(username);
            usuario.setDisplayName(displayName);
        }
        return repository.save(usuario);
    }

    public ProfileDTO perfilActual() {
        UserAccount usuario = usuarioActual();
        Set<Role> roles = EnumSet.noneOf(Role.class);
        for (Role rol : Role.values()) {
            if (ClinicalAccess.has(rol)) roles.add(rol);
        }
        Set<String> permisos = new LinkedHashSet<>();
        if (!roles.isEmpty()) {
            permisos.addAll(List.of("BED_READ", "QR_READ", "QR_SCAN", "PATIENT_READ", "VITAL_SIGNS_WRITE",
                    "CLINICAL_HISTORY_READ", "CLINICAL_HISTORY_WRITE", "PATIENT_DOCUMENT_READ"));
        }
        if (ClinicalAccess.isFull()) {
            permisos.addAll(List.of("PATIENT_WRITE", "ASSIGNMENT_WRITE", "STUDY_READ", "PATIENT_DOCUMENT_WRITE",
                    "CLINICAL_HISTORY_EXPORT"));
        }
        if (roles.contains(Role.ROOT)) {
            permisos.addAll(List.of("BED_WRITE", "QR_ROTATE", "USER_ADMIN", "AUDIT_READ"));
        }
        return ProfileDTO.builder().userId(usuario.getId()).username(usuario.getUsername())
                .displayName(usuario.getDisplayName()).roles(roles).permissions(permisos).build();
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> buscarPorSubject(String subject) {
        return ((UserAccountRepository) repository).findByExternalSubject(subject);
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> buscarPorUsername(String username) {
        return ((UserAccountRepository) repository).findByUsernameIgnoreCaseAndEliminadoFalse(username);
    }

    /** Crea la identidad en el proveedor (Keycloak, o la credencial local) antes de guardar la cuenta. */
    @Override
    public UserAccountDTO alta(UserAccountDTO dto) {
        if (dto.getUsername() == null || dto.getUsername().isBlank()) {
            throw new ErrorServiceException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Debe indicar el nombre de usuario");
        }
        if (dto.getInitialPassword() == null || dto.getInitialPassword().isBlank()) {
            throw new ErrorServiceException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Debe indicar la contraseña inicial");
        }
        UserAccount actor = usuarioActual();
        Set<Role> roles = Set.copyOf(dto.getRoles());
        String subject = keycloakAdminService.create(dto.getUsername(), dto.getDisplayName(), dto.getInitialPassword(), roles);
        UserAccount usuario = ((UserAccountRepository) repository).findByExternalSubject(subject)
                .orElseGet(() -> adaptador.toEntity(dto));
        if (usuario.isEliminado()) {
            throw ErrorServiceException.conflicto("USER_DELETED", "El usuario fue eliminado");
        }
        usuario.setExternalSubject(subject);
        usuario.setUsername(dto.getUsername());
        usuario.setDisplayName(dto.getDisplayName());
        usuario.setEnabled(true);
        usuario.getRoles().clear();
        usuario.getRoles().addAll(roles);
        UserAccount guardado = repository.saveAndFlush(usuario);
        auditEventService.registrar(actor, "USER_CREATED", "USER", guardado.getId(),
                Map.of("username", guardado.getUsername(), "roles", roles, "temporaryPassword", true));
        return aDTO(guardado);
    }

    @Override
    protected void preModificacion(UserAccount usuario, UserAccountDTO dto) {
        UserAccount actor = usuarioActual();
        if (usuario.getId().equals(actor.getId()) && (!dto.isEnabled() || !dto.getRoles().contains(Role.ROOT))) {
            throw new ErrorServiceException(HttpStatus.UNPROCESSABLE_ENTITY, "SELF_LOCKOUT",
                    "No puede deshabilitarse ni quitarse ROOT a sí mismo");
        }
        keycloakAdminService.update(usuario.getExternalSubject(), usuario.getUsername(), dto.getDisplayName(),
                dto.isEnabled(), Set.copyOf(dto.getRoles()));
    }

    @Override
    protected void postModificacion(UserAccount usuario) {
        auditEventService.registrar(usuarioActual(), "USER_UPDATED", "USER", usuario.getId(),
                Map.of("enabled", usuario.isEnabled(), "roles", Set.copyOf(usuario.getRoles())));
    }

    @Override
    protected void validar(BaseUseCaseService useCase, UserAccount usuario) {
        if (useCase == BaseUseCaseService.BAJA && usuario.getId().equals(usuarioActual().getId())) {
            throw new ErrorServiceException(HttpStatus.UNPROCESSABLE_ENTITY, "SELF_LOCKOUT", "No puede eliminar su propio usuario");
        }
    }

    /** La baja también deshabilita la identidad para que no pueda volver a iniciar sesión. */
    @Override
    protected void preBaja(UserAccount usuario) {
        keycloakAdminService.update(usuario.getExternalSubject(), usuario.getUsername(), usuario.getDisplayName(),
                false, Set.copyOf(usuario.getRoles()));
        usuario.setEnabled(false);
    }

    @Override
    protected void postBaja(UserAccount usuario) {
        auditEventService.registrar(usuarioActual(), "USER_DELETED", "USER", usuario.getId(),
                Map.of("username", usuario.getUsername()));
    }

    @Override
    protected String mensajeNoEncontrada() {
        return "Usuario no encontrado";
    }

    private String claim(JwtAuthenticationToken jwt, String nombre, String valorPorDefecto) {
        String valor = jwt.getToken().getClaimAsString(nombre);
        return valor == null || valor.isBlank() ? valorPorDefecto : valor;
    }
}
