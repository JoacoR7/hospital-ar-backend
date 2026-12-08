package com.hospitalar.backend.security;

import com.hospitalar.backend.business.domain.enumeration.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/** Alcance clínico del usuario de la request: enfermería no recibe estudios, notas médicas ni exportaciones. */
public final class ClinicalAccess {
    private ClinicalAccess() {}

    public static boolean isFull() {
        return has(Role.ROOT) || has(Role.MEDICO);
    }

    public static boolean has(Role rol) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (("ROLE_" + rol.name()).equals(authority.getAuthority())) return true;
        }
        return false;
    }
}
