package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.logic.dto.LoginDTO;
import com.hospitalar.backend.business.logic.dto.LoginResultDTO;
import com.hospitalar.backend.business.logic.service.LocalLoginService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login propio del perfil local; en producción la identidad es de Keycloak y esta ruta no existe. */
@RestController
@Profile("local")
@RequestMapping("/api/v1/auth")
public class AuthRestController {
    private final LocalLoginService localLoginService;

    public AuthRestController(LocalLoginService localLoginService) {
        this.localLoginService = localLoginService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResultDTO> login(@Valid @RequestBody LoginDTO dto) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(localLoginService.login(dto));
    }
}
