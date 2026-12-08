package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.BaseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.Optional;
import java.util.UUID;

@NoRepositoryBean
public interface BaseRepository<T extends BaseEntity> extends JpaRepository<T, UUID>, JpaSpecificationExecutor<T> {
    Page<T> findByEliminadoFalse(Pageable pageable);

    Optional<T> findByIdAndEliminadoFalse(UUID id);

    long countByEliminadoFalse();
}
