package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.Bed;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BedRepository extends JpaRepository<Bed, UUID> {
    Optional<Bed> findByQrPublicId(String qrPublicId);
    boolean existsByVisibleCode(String visibleCode);
}
