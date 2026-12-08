package com.hospitalar.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Responde los rechazos de ReglasAutorizacion con el mismo formato que ErrorServiceExceptionHandler. */
@Component
public class AccesoDenegadoHandler implements AccessDeniedHandler {
    private final ObjectMapper objectMapper;

    public AccesoDenegadoHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        Object correlationId = request.getAttribute(CorrelationIdFilter.ATTRIBUTE);
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("type", "urn:hospital-ar:error:access_denied");
        cuerpo.put("title", "ACCESS_DENIED");
        cuerpo.put("status", HttpStatus.FORBIDDEN.value());
        cuerpo.put("detail", "No tiene permiso para realizar esta operación");
        cuerpo.put("instance", request.getRequestURI());
        cuerpo.put("code", "ACCESS_DENIED");
        cuerpo.put("correlationId", correlationId instanceof UUID ? correlationId : UUID.randomUUID());
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), cuerpo);
    }
}
