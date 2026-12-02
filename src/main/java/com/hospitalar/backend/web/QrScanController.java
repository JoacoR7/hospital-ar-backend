package com.hospitalar.backend.web;

import com.hospitalar.backend.service.HospitalService;
import com.hospitalar.backend.service.QrScanRateLimiter;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/qr-scans")
public class QrScanController {
    private final HospitalService hospital;
    private final QrScanRateLimiter rateLimiter;
    public QrScanController(HospitalService hospital, QrScanRateLimiter rateLimiter) { this.hospital = hospital; this.rateLimiter = rateLimiter; }
    @PostMapping
    @PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
    public ApiModels.QrScanResponse scan(@Valid @RequestBody ApiModels.QrScanRequest request, Authentication auth) {
        rateLimiter.requireAllowed(auth.getName());
        return hospital.scan(request, auth);
    }
}
