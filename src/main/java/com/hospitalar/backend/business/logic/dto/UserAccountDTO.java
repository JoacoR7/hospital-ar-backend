package com.hospitalar.backend.business.logic.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.hospitalar.backend.business.domain.enumeration.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class UserAccountDTO extends BaseDTO {
    /** Obligatorio al dar de alta; no se modifica después. */
    @Size(max = 120)
    private String username;
    @NotBlank
    @Size(max = 160)
    private String displayName;
    private boolean enabled;
    @NotEmpty
    private Set<Role> roles;
    /** Sólo al dar de alta; nunca se devuelve. */
    @Size(min = 12, max = 128)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String initialPassword;
}
