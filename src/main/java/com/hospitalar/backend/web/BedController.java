package com.hospitalar.backend.web;

import com.hospitalar.backend.service.HospitalService;
import com.hospitalar.backend.service.QrImageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/beds")
public class BedController {
    private final HospitalService hospital;
    private final QrImageService images;
    public BedController(HospitalService hospital, QrImageService images) { this.hospital = hospital; this.images = images; }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
    public Page<ApiModels.BedResponse> list(Pageable pageable) { return hospital.listBeds(pageable); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
    public ApiModels.BedResponse get(@PathVariable UUID id) { return hospital.getBed(id); }

    @PostMapping
    @PreAuthorize("hasRole('ROOT')")
    public ResponseEntity<ApiModels.BedResponse> create(@Valid @RequestBody ApiModels.BedRequest request, Authentication auth) {
        return ResponseEntity.status(201).body(hospital.createBed(request, auth));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ROOT')")
    public ApiModels.BedResponse update(@PathVariable UUID id, @Valid @RequestBody ApiModels.BedRequest request, Authentication auth) {
        return hospital.updateBed(id, request, auth);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROOT')")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @RequestParam long version, Authentication auth) {
        hospital.deleteBed(id, version, auth);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/qr")
    @PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
    public ApiModels.QrMetadata qr(@PathVariable UUID id, Authentication auth) { return hospital.qr(id, auth); }

    @PostMapping("/{id}/qr-rotations")
    @PreAuthorize("hasRole('ROOT')")
    public ApiModels.QrMetadata rotate(@PathVariable UUID id, Authentication auth) { return hospital.rotateQr(id, auth); }

    @GetMapping(value = "/{id}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
    public ResponseEntity<byte[]> png(@PathVariable UUID id, Authentication auth) {
        String payload = hospital.qr(id, auth).payload();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=bed-qr.png").body(images.png(payload));
    }

    @GetMapping(value = "/{id}/qr.svg", produces = "image/svg+xml")
    @PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
    public ResponseEntity<byte[]> svg(@PathVariable UUID id, Authentication auth) {
        String payload = hospital.qr(id, auth).payload();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=bed-qr.svg").body(images.svg(payload));
    }

    @GetMapping("/{id}/assignments")
    @PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
    public List<ApiModels.AssignmentResponse> history(@PathVariable UUID id) { return hospital.assignmentHistory(id); }
}
