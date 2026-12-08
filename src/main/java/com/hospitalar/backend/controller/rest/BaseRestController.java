package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.domain.entity.BaseEntity;
import com.hospitalar.backend.business.logic.dto.BaseDTO;
import com.hospitalar.backend.business.logic.service.BaseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

/** CRUD genérico. Los permisos por rol de cada ruta se definen en ReglasAutorizacion. */
public abstract class BaseRestController<T extends BaseEntity, D extends BaseDTO> {

    protected final BaseService<T, D> baseService;

    protected BaseRestController(BaseService<T, D> baseService) {
        this.baseService = baseService;
    }

    @GetMapping
    public ResponseEntity<Page<D>> listar(Pageable pageable) {
        return ResponseEntity.ok(baseService.listar(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<D> obtener(@PathVariable UUID id) {
        return ResponseEntity.ok(baseService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<D> alta(@Valid @RequestBody D dto) {
        return new ResponseEntity<>(baseService.alta(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<D> modificar(@PathVariable UUID id, @Valid @RequestBody D dto) {
        return ResponseEntity.ok(baseService.modificar(id, dto));
    }

    /** La versión leída por el cliente evita eliminar un recurso que otro usuario modificó. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> baja(@PathVariable UUID id, @RequestParam long version) {
        baseService.baja(id, version);
        return ResponseEntity.noContent().build();
    }
}
