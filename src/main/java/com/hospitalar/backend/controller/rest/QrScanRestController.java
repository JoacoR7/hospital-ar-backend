package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.logic.dto.QrScanDTO;
import com.hospitalar.backend.business.logic.dto.QrScanResultDTO;
import com.hospitalar.backend.business.logic.service.QrScanService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/qr-scans")
public class QrScanRestController {
    private final QrScanService qrScanService;

    public QrScanRestController(QrScanService qrScanService) {
        this.qrScanService = qrScanService;
    }

    @PostMapping
    public ResponseEntity<QrScanResultDTO> escanear(@Valid @RequestBody QrScanDTO dto) {
        return ResponseEntity.ok(qrScanService.escanear(dto));
    }
}
