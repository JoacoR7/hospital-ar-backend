package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** AuditEvent no tiene baja lógica, por eso no extiende BaseRepository. */
@Repository
public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
}
