package com.hospitalar.backend.business.logic.dto.adapter;

import java.util.List;

public abstract class BaseAdapter<E, D> {
    public abstract E toEntity(D dto);

    public abstract D toDTO(E entidad);

    /**
     * Copia en la entidad existente los datos modificables del DTO. Sólo lo implementan los adapters de
     * entidades que se modifican con el caso de uso genérico de BaseService.
     */
    public void actualizarEntidad(E entidad, D dto) {
        throw new UnsupportedOperationException("La entidad no se modifica con el caso de uso genérico");
    }

    public List<D> listDTO(List<E> entidades) {
        if (entidades == null) {
            return List.of();
        }
        return entidades.stream().map(this::toDTO).toList();
    }

    public List<E> listEntity(List<D> dtos) {
        if (dtos == null) {
            return List.of();
        }
        return dtos.stream().map(this::toEntity).toList();
    }
}
