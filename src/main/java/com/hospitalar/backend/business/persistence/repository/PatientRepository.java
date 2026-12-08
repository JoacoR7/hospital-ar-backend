package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.Patient;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientRepository extends BaseRepository<Patient> {
}
