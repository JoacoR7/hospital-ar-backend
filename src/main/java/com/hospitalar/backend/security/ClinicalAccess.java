package com.hospitalar.backend.security;

import org.springframework.security.core.Authentication;

/** Alcance clínico según el rol: enfermería no recibe estudios, notas médicas ni exportaciones. */
public final class ClinicalAccess {
    private ClinicalAccess() {}

    public static boolean isFull(Authentication auth) { return has(auth, "ROOT") || has(auth, "MEDICO"); }

    public static boolean has(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }
}
