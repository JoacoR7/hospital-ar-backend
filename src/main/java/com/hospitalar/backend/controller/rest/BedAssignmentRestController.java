package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.logic.dto.BedAssignmentDTO;
import com.hospitalar.backend.business.logic.dto.CreateBedAssignmentDTO;
import com.hospitalar.backend.business.logic.dto.EndBedAssignmentDTO;
import com.hospitalar.backend.business.logic.service.BedAssignmentFacadeService;
import com.hospitalar.backend.business.logic.service.BedAssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** No extiende BaseRestController: una asignación se crea, finaliza o elimina, pero no se edita. */
@RestController
@RequestMapping("/api/v1/bed-assignments")
public class BedAssignmentRestController {
    private final BedAssignmentFacadeService bedAssignmentFacadeService;
    private final BedAssignmentService bedAssignmentService;

    public BedAssignmentRestController(BedAssignmentFacadeService bedAssignmentFacadeService,
                                       BedAssignmentService bedAssignmentService) {
        this.bedAssignmentFacadeService = bedAssignmentFacadeService;
        this.bedAssignmentService = bedAssignmentService;
    }

    @PostMapping
    public ResponseEntity<BedAssignmentDTO> asignar(@Valid @RequestBody CreateBedAssignmentDTO dto) {
        return new ResponseEntity<>(bedAssignmentFacadeService.asignar(dto), HttpStatus.CREATED);
    }

    @PostMapping("/{id}/end")
    public ResponseEntity<BedAssignmentDTO> finalizar(@PathVariable UUID id, @Valid @RequestBody EndBedAssignmentDTO dto) {
        return ResponseEntity.ok(bedAssignmentService.finalizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> baja(@PathVariable UUID id, @RequestParam long version) {
        bedAssignmentService.baja(id, version);
        return ResponseEntity.noContent().build();
    }
}
