package com.hospitalar.backend.business.logic.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.UUID;

/** La versión viaja en ambos sentidos: el cliente la devuelve al modificar o eliminar (bloqueo optimista). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public abstract class BaseDTO implements Serializable {
    protected UUID id;
    protected Long version;
}
