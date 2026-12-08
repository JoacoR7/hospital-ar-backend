package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.Bed;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BedRepository extends BaseRepository<Bed> {
    Optional<Bed> findByQrPublicIdAndEliminadoFalse(String qrPublicId);
}
