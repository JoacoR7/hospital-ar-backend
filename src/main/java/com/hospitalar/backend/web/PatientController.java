package com.hospitalar.backend.web;

import com.hospitalar.backend.service.HospitalService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
@PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
public class PatientController {
    private final HospitalService hospital;
    public PatientController(HospitalService hospital) { this.hospital = hospital; }
    @GetMapping public Page<ApiModels.PatientResponse> list(Pageable pageable, Authentication a) { return hospital.listPatients(pageable, a); }
    @GetMapping("/{id}") public ApiModels.PatientResponse get(@PathVariable UUID id, Authentication a) { return hospital.getPatient(id, a); }
    @PostMapping @PreAuthorize("hasAnyRole('ROOT','MEDICO')")
    public ResponseEntity<ApiModels.PatientResponse> create(@Valid @RequestBody ApiModels.PatientRequest r, Authentication a) { return ResponseEntity.status(201).body(hospital.createPatient(r, a)); }
    @PutMapping("/{id}/vital-signs")
    public ApiModels.PatientResponse updateVitalSigns(@PathVariable UUID id, @Valid @RequestBody ApiModels.VitalSignsRequest r, Authentication a) { return hospital.updateVitalSigns(id, r, a); }
    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('ROOT','MEDICO')")
    public ApiModels.PatientResponse update(@PathVariable UUID id, @Valid @RequestBody ApiModels.PatientRequest r, Authentication a) { return hospital.updatePatient(id, r, a); }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ROOT')")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @RequestParam long version, Authentication a) {
        hospital.deletePatient(id, version, a);
        return ResponseEntity.noContent().build();
    }
}
