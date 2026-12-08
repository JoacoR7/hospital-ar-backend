package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.logic.dto.BedAssignmentDTO;
import com.hospitalar.backend.business.logic.dto.BedDTO;
import com.hospitalar.backend.business.logic.dto.QrMetadataDTO;
import com.hospitalar.backend.business.logic.service.BedAssignmentService;
import com.hospitalar.backend.business.logic.service.BedService;
import com.hospitalar.backend.business.logic.service.QrImageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/beds")
public class BedRestController extends BaseRestController<Bed, BedDTO> {
    private final BedService bedService;
    private final BedAssignmentService bedAssignmentService;
    private final QrImageService qrImageService;

    public BedRestController(BedService bedService, BedAssignmentService bedAssignmentService,
                             QrImageService qrImageService) {
        super(bedService);
        this.bedService = bedService;
        this.bedAssignmentService = bedAssignmentService;
        this.qrImageService = qrImageService;
    }

    @GetMapping("/{id}/qr")
    public ResponseEntity<QrMetadataDTO> qr(@PathVariable UUID id) {
        return ResponseEntity.ok(bedService.qr(id));
    }

    @PostMapping("/{id}/qr-rotations")
    public ResponseEntity<QrMetadataDTO> rotarQr(@PathVariable UUID id) {
        return ResponseEntity.ok(bedService.rotarQr(id));
    }

    @GetMapping(value = "/{id}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qrPng(@PathVariable UUID id) {
        byte[] imagen = qrImageService.png(bedService.qr(id).getPayload());
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=bed-qr.png").body(imagen);
    }

    @GetMapping(value = "/{id}/qr.svg", produces = "image/svg+xml")
    public ResponseEntity<byte[]> qrSvg(@PathVariable UUID id) {
        byte[] imagen = qrImageService.svg(bedService.qr(id).getPayload());
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=bed-qr.svg").body(imagen);
    }

    @GetMapping("/{id}/assignments")
    public ResponseEntity<List<BedAssignmentDTO>> historialAsignaciones(@PathVariable UUID id) {
        return ResponseEntity.ok(bedAssignmentService.historialDeCama(id));
    }
}
