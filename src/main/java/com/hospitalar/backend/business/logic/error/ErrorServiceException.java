package com.hospitalar.backend.business.logic.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Error de negocio. El mensaje se muestra al cliente; el estado HTTP y el código acompañan la respuesta
 * que arma ErrorServiceExceptionHandler.
 */
@Getter
public class ErrorServiceException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public ErrorServiceException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static ErrorServiceException noEncontrado(String mensaje) {
        return new ErrorServiceException(HttpStatus.NOT_FOUND, "NOT_FOUND", mensaje);
    }

    public static ErrorServiceException conflicto(String code, String mensaje) {
        return new ErrorServiceException(HttpStatus.CONFLICT, code, mensaje);
    }
}
