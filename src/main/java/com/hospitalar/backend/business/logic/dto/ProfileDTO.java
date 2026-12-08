package com.hospitalar.backend.business.logic.dto;

import com.hospitalar.backend.business.domain.enumeration.Role;

import java.util.Set;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileDTO {
    private UUID userId;
    private String username;
    private String displayName;
    private Set<Role> roles;
    private Set<String> permissions;
}
