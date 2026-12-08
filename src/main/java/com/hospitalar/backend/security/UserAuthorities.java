package com.hospitalar.backend.security;

import com.hospitalar.backend.business.domain.enumeration.Role;
import com.hospitalar.backend.business.logic.service.UserAccountService;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Roles efectivos de un JWT. Los de la cuenta local prevalecen y la app móvil nunca recibe ROOT. */
@Component
public class UserAuthorities implements Converter<Jwt, AbstractAuthenticationToken> {
    public static final String MOBILE_CLIENT = "hospital-ar-mobile";
    private final UserAccountService userAccountService;

    public UserAuthorities(UserAccountService userAccountService) { this.userAccountService = userAccountService; }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<Role> roles = EnumSet.noneOf(Role.class);
        roles.addAll(userAccountService.buscarPorSubject(jwt.getSubject())
                .map(user -> user.isEnabled() && !user.isEliminado() ? user.getRoles() : Set.<Role>of())
                .orElseGet(() -> tokenRoles(jwt)));
        if (MOBILE_CLIENT.equals(jwt.getClaimAsString("azp"))) roles.remove(Role.ROOT);
        List<SimpleGrantedAuthority> authorities = roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList();
        return new JwtAuthenticationToken(jwt, authorities, jwt.getClaimAsString("preferred_username"));
    }

    /** Roles declarados por el proveedor de identidad, sin el recorte por cliente. */
    public static Set<Role> tokenRoles(Jwt jwt) {
        Set<Role> roles = EnumSet.noneOf(Role.class);
        Object realmAccess = jwt.getClaim("realm_access");
        if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> names) {
            Arrays.stream(Role.values()).filter(role -> names.contains(role.name())).forEach(roles::add);
        }
        return roles;
    }
}
