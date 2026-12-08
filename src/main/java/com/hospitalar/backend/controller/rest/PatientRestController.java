package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.logic.dto.PatientDTO;
import com.hospitalar.backend.business.logic.dto.VitalSignsDTO;
import com.hospitalar.backend.business.logic.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientRestController extends BaseRestController<Patient, PatientDTO> {
    private final PatientService patientService;

    public PatientRestController(PatientService patientService) {
        super(patientService);
        this.patientService = patientService;
    }

    @PutMapping("/{id}/vital-signs")
    public ResponseEntity<PatientDTO> actualizarSignosVitales(@PathVariable UUID id, @Valid @RequestBody VitalSignsDTO dto) {
        return ResponseEntity.ok(patientService.actualizarSignosVitales(id, dto));
    }
}
