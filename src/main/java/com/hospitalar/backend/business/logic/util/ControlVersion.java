package com.hospitalar.backend.business.logic.util;

import com.hospitalar.backend.business.logic.error.ErrorServiceException;

/** Bloqueo optimista: el cliente informa la versión que leyó y se rechaza si el recurso cambió. */
public final class ControlVersion {
    private ControlVersion() {}

    public static void verificar(long actual, Long informada) {
        if (informada == null || actual != informada) {
            throw ErrorServiceException.conflicto("STALE_VERSION", "El recurso fue modificado; recargue antes de continuar");
        }
    }
}
