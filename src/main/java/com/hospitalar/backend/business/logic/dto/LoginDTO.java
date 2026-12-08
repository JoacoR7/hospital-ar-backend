package com.hospitalar.backend.business.logic.dto;

import com.hospitalar.backend.business.domain.enumeration.LoginClient;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class LoginDTO {
    @NotBlank
    @Size(max = 120)
    private String username;
    @NotBlank
    @Size(max = 128)
    private String password;
    @NotNull
    private LoginClient client;
}
