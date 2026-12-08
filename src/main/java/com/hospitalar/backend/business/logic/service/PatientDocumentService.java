package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.Patient;
import com.hospitalar.backend.business.domain.entity.PatientDocument;
import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.domain.enumeration.DocumentCategory;
import com.hospitalar.backend.business.logic.dto.DocumentContentDTO;
import com.hospitalar.backend.business.logic.dto.PatientDocumentDTO;
import com.hospitalar.backend.business.logic.dto.adapter.PatientDocumentAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.persistence.repository.PatientDocumentRepository;
import com.hospitalar.backend.security.ClinicalAccess;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Archivos adjuntos del paciente. Los bytes se guardan en la base, nunca como ruta a un archivo del servidor. */
@Service
@Transactional(rollbackFor = Exception.class)
public class PatientDocumentService extends BaseService<PatientDocument, PatientDocumentDTO> {
    public static final long MAX_FILE_BYTES = 10 * 1024 * 1024;
    private final PatientDocumentAdapter patientDocumentAdapter;
    private final UserAccountService userAccountService;
    private final AuditEventService auditEventService;

    public PatientDocumentService(PatientDocumentRepository repository, PatientDocumentAdapter adaptador,
                                  UserAccountService userAccountService, AuditEventService auditEventService) {
        super(repository, adaptador);
        this.patientDocumentAdapter = adaptador;
        this.userAccountService = userAccountService;
        this.auditEventService = auditEventService;
    }

    @Transactional(readOnly = true)
    public List<PatientDocumentDTO> listarDePaciente(UUID patientId) {
        return ((PatientDocumentRepository) repository).findByPatient_IdAndEliminadoFalseOrderByCreatedAtDesc(patientId)
                .stream().filter(metadatos -> visible(metadatos.getCategory()))
                .map(patientDocumentAdapter::toDTO).toList();
    }

    public PatientDocumentDTO subir(Patient paciente, MultipartFile archivo, DocumentCategory categoria, String descripcion) {
        if (archivo.isEmpty()) {
            throw new ErrorServiceException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "El archivo está vacío");
        }
        if (archivo.getSize() > MAX_FILE_BYTES) {
            throw new ErrorServiceException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", "El archivo supera los 10 MB");
        }
        if (descripcion.length() > 1000) {
            throw new ErrorServiceException(HttpStatus.BAD_REQUEST, "INVALID_DESCRIPTION",
                    "La descripción supera los 1000 caracteres");
        }
        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException ex) {
            throw new ErrorServiceException(HttpStatus.BAD_REQUEST, "INVALID_FILE", "No se pudo leer el archivo");
        }
        String nombre = safeName(archivo.getOriginalFilename());
        UserAccount actor = userAccountService.usuarioActual();
        PatientDocument documento = new PatientDocument();
        documento.setPatient(paciente);
        documento.setFileName(nombre);
        documento.setMediaType(detectType(nombre, contenido));
        documento.setCategory(categoria);
        documento.setDescription(descripcion.trim());
        documento.setUploadedBy(actor.getId());
        documento.setUploadedByName(actor.getDisplayName());
        documento.setContent(contenido);
        documento.setSizeBytes(contenido.length);
        PatientDocument guardado = repository.saveAndFlush(documento);
        auditEventService.registrar(actor, "PATIENT_DOCUMENT_UPLOADED", "PATIENT_DOCUMENT", guardado.getId(),
                Map.of("patientId", paciente.getId(), "sizeBytes", contenido.length, "category", categoria.name()));
        return adaptador.toDTO(guardado);
    }

    public DocumentContentDTO contenido(UUID patientId, UUID documentId) {
        PatientDocument documento = ((PatientDocumentRepository) repository)
                .findByIdAndPatient_IdAndEliminadoFalse(documentId, patientId)
                .orElseThrow(() -> new ErrorServiceException(HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND",
                        "Archivo no encontrado para este paciente"));
        if (!visible(documento.getCategory())) {
            throw new ErrorServiceException(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                    "No tiene permiso para realizar esta operación");
        }
        auditEventService.registrar(userAccountService.usuarioActual(), "PATIENT_DOCUMENT_READ", "PATIENT_DOCUMENT",
                documentId, Map.of("patientId", patientId));
        return DocumentContentDTO.builder().fileName(documento.getFileName()).mediaType(documento.getMediaType())
                .bytes(documento.getContent()).build();
    }

    /** Enfermería sólo accede a archivos generales; estudios e historia clínica son del equipo médico. */
    private boolean visible(DocumentCategory categoria) {
        return categoria == DocumentCategory.OTHER || ClinicalAccess.isFull();
    }

    /** Quita la ruta que mandan algunos navegadores y los caracteres de control, que romperían los encabezados. */
    static String safeName(String original) {
        String nombre = original == null ? "archivo" : original.replace('\\', '/');
        nombre = nombre.substring(nombre.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").trim();
        if (nombre.isBlank() || nombre.length() > 180) {
            throw new ErrorServiceException(HttpStatus.BAD_REQUEST, "INVALID_FILENAME",
                    "Nombre de archivo inválido (máximo 180 caracteres)");
        }
        return nombre;
    }

    /** El tipo sale del contenido y debe coincidir con la extensión: no se confía en el Content-Type del cliente. */
    static String detectType(String nombre, byte[] contenido) {
        String minusculas = nombre.toLowerCase(Locale.ROOT);
        if (minusculas.endsWith(".pdf") && empiezaCon(contenido, new byte[]{37, 80, 68, 70, 45})) return "application/pdf";
        if (minusculas.endsWith(".png") && empiezaCon(contenido, new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10})) return "image/png";
        if ((minusculas.endsWith(".jpg") || minusculas.endsWith(".jpeg"))
                && empiezaCon(contenido, new byte[]{(byte) 255, (byte) 216, (byte) 255})) return "image/jpeg";
        if (minusculas.endsWith(".txt") && esTexto(contenido)) return "text/plain";
        throw new ErrorServiceException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE",
                "Usá archivos PDF, JPG, PNG o TXT válidos");
    }

    private static boolean empiezaCon(byte[] contenido, byte[] firma) {
        if (contenido.length < firma.length) return false;
        for (int i = 0; i < firma.length; i++) {
            if (contenido[i] != firma[i]) return false;
        }
        return true;
    }

    private static boolean esTexto(byte[] contenido) {
        try {
            StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(contenido));
        } catch (CharacterCodingException ex) {
            return false;
        }
        for (byte b : contenido) {
            if (b == 0) return false;
        }
        return true;
    }
}
