package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.logic.dto.ProfileDTO;
import com.hospitalar.backend.business.logic.service.UserAccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class ProfileRestController {
    private final UserAccountService userAccountService;

    public ProfileRestController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping
    public ResponseEntity<ProfileDTO> perfil() {
        return ResponseEntity.ok(userAccountService.perfilActual());
    }
}
