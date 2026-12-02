package com.hospitalar.backend.web;

import com.hospitalar.backend.service.LocalLoginService;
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
public class LocalAuthController {
    private final LocalLoginService logins;
    public LocalAuthController(LocalLoginService logins) { this.logins = logins; }

    @PostMapping("/login")
    public ResponseEntity<ApiModels.LoginResponse> login(@Valid @RequestBody ApiModels.LoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(logins.login(request));
    }
}
