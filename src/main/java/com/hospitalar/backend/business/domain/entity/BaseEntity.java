package com.hospitalar.backend.business.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Base de todas las entidades con baja lógica. La versión, la fecha de alta y la de modificación las
 * administra JPA, por eso no tienen setter.
 */
@Getter
@Setter
@MappedSuperclass
@NoArgsConstructor
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    protected UUID id;

    @Version
    @Setter(AccessLevel.NONE)
    protected long version;

    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    protected Instant createdAt;

    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    protected Instant updatedAt;

    @Column(nullable = false, columnDefinition = "boolean default false")
    protected boolean eliminado = false;

    @PrePersist
    void registrarAlta() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void registrarModificacion() {
        updatedAt = Instant.now();
    }
}
