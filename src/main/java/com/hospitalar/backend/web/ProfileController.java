package com.hospitalar.backend.web;

import com.hospitalar.backend.domain.Role;
import com.hospitalar.backend.domain.UserAccount;
import com.hospitalar.backend.repository.UserAccountRepository;
import com.hospitalar.backend.service.AuditService;
import com.hospitalar.backend.service.CurrentUserService;
import com.hospitalar.backend.service.UserAdministrationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashSet;
import java.util.Set;

@RestController
@RequestMapping("/api/v1")
public class ProfileController {
    private final CurrentUserService currentUsers;
    private final UserAccountRepository users;
    private final AuditService audit;
    private final UserAdministrationService userAdministration;
    public ProfileController(CurrentUserService currentUsers, UserAccountRepository users, AuditService audit,
                             UserAdministrationService userAdministration) {
        this.currentUsers = currentUsers; this.users = users; this.audit = audit;
        this.userAdministration = userAdministration;
    }

    @GetMapping("/me")
    public ApiModels.MeResponse me(Authentication auth) {
        UserAccount user = currentUsers.require(auth);
        Set<String> permissions = new LinkedHashSet<>(Set.of("BED_READ", "QR_READ", "PATIENT_WRITE", "ASSIGNMENT_WRITE", "QR_SCAN"));
        permissions.addAll(Set.of("CLINICAL_HISTORY_READ","CLINICAL_HISTORY_WRITE","PATIENT_DOCUMENT_READ","PATIENT_DOCUMENT_WRITE","CLINICAL_HISTORY_EXPORT"));
        if (user.getRoles().contains(Role.ROOT)) permissions.addAll(Set.of("BED_WRITE", "QR_ROTATE", "USER_ADMIN", "AUDIT_READ"));
        return new ApiModels.MeResponse(user.getId(), user.getUsername(), user.getDisplayName(), user.getRoles(), permissions);
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ROOT')")
    public Page<ApiModels.UserResponse> users(Pageable pageable) {
        return users.findByEliminadoFalse(pageable).map(UserAdministrationService::dto);
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ROOT')")
    public ApiModels.UserResponse createUser(@Valid @RequestBody ApiModels.CreateUserRequest request,
                                             Authentication auth) {
        return userAdministration.create(request, auth);
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ROOT')")
    public ApiModels.UserResponse updateUser(@PathVariable java.util.UUID id,
                                             @Valid @RequestBody ApiModels.UpdateUserRequest request,
                                             Authentication auth) {
        return userAdministration.update(id, request, auth);
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ROOT')")
    public ResponseEntity<Void> deleteUser(@PathVariable java.util.UUID id, @RequestParam long version, Authentication auth) {
        userAdministration.delete(id, version, auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/audit-events")
    @PreAuthorize("hasRole('ROOT')")
    public Page<ApiModels.AuditResponse> audit(Pageable pageable) {
        return audit.list(pageable).map(e -> new ApiModels.AuditResponse(e.getId(), e.getOccurredAt(), e.getActorUsername(), e.getAction(), e.getEntityType(), e.getEntityId(), e.getOutcome(), e.getCorrelationId(), e.getChangesRedacted()));
    }
}
