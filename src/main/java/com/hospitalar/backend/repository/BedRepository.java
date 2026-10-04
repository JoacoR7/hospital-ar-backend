package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.Bed;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface BedRepository extends JpaRepository<Bed, UUID> {
    Page<Bed> findByEliminadoFalse(Pageable pageable);
    Optional<Bed> findByIdAndEliminadoFalse(UUID id);
    Optional<Bed> findByQrPublicIdAndEliminadoFalse(String qrPublicId);
    boolean existsByVisibleCode(String visibleCode);
}
