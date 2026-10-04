package com.hospitalar.backend.web;

import com.hospitalar.backend.service.HospitalService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/bed-assignments")
@PreAuthorize("hasAnyRole('ROOT','MEDICO')")
public class AssignmentController {
    private final HospitalService hospital;
    public AssignmentController(HospitalService hospital) { this.hospital = hospital; }
    @PostMapping public ResponseEntity<ApiModels.AssignmentResponse> assign(@Valid @RequestBody ApiModels.CreateAssignmentRequest r, Authentication a) { return ResponseEntity.status(201).body(hospital.assign(r, a)); }
    @PostMapping("/{id}/end") public ApiModels.AssignmentResponse end(@PathVariable UUID id, @Valid @RequestBody ApiModels.EndAssignmentRequest r, Authentication a) { return hospital.endAssignment(id, r, a); }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ROOT')")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @RequestParam long version, Authentication a) {
        hospital.deleteAssignment(id, version, a);
        return ResponseEntity.noContent().build();
    }
}
