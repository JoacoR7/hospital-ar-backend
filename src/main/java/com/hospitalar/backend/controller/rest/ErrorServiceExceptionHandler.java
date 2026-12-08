package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.security.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.UUID;

/**
 * Respuesta de todos los controllers a los errores: ErrorServiceException conserva su estado y código, y
 * el resto se traduce a un ProblemDetail sin exponer detalles internos.
 */
@RestControllerAdvice
public class ErrorServiceExceptionHandler {
    @ExceptionHandler({org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class,
        org.springframework.web.multipart.support.MissingServletRequestPartException.class})
    ProblemDetail invalidParameter(Exception ex,HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST,"INVALID_PARAMETER","Falta un parámetro o su formato no es válido",request);
    }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    ProblemDetail uploadTooLarge(Exception ex,HttpServletRequest request) {
        return problem(HttpStatus.PAYLOAD_TOO_LARGE,"FILE_TOO_LARGE","El archivo supera los 10 MB",request);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    ProblemDetail forbidden(Exception ex,HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN,"ACCESS_DENIED","No tiene permiso para realizar esta operación",request);
    }
    @ExceptionHandler(ErrorServiceException.class)
    ProblemDetail errorServicio(ErrorServiceException ex, HttpServletRequest request) {
        return problem(ex.getStatus(), ex.getCode(), ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "La solicitud contiene campos inválidos", request);
        detail.setProperty("fieldErrors", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> java.util.Map.of("field", error.getField(), "message", "valor inválido")).toList());
        return detail;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail malformed(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "MALFORMED_JSON", "La solicitud JSON no es válida", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "DATA_CONFLICT", "El recurso entra en conflicto con datos existentes", request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail optimistic(ObjectOptimisticLockingFailureException ex, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "STALE_VERSION", "El recurso fue modificado; recargue antes de continuar", request);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception ex, HttpServletRequest request) {
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "No fue posible procesar la solicitud", request);
    }

    private ProblemDetail problem(HttpStatus status, String code, String message, HttpServletRequest request) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setType(URI.create("urn:hospital-ar:error:" + code.toLowerCase()));
        detail.setTitle(code);
        detail.setInstance(URI.create(request.getRequestURI()));
        detail.setProperty("code", code);
        Object correlation = request.getAttribute(CorrelationIdFilter.ATTRIBUTE);
        detail.setProperty("correlationId", correlation instanceof UUID ? correlation : UUID.randomUUID());
        return detail;
    }
}
