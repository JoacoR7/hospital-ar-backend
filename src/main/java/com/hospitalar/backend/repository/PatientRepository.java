package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Page<Patient> findByEliminadoFalse(Pageable pageable);
    Optional<Patient> findByIdAndEliminadoFalse(UUID id);
}
