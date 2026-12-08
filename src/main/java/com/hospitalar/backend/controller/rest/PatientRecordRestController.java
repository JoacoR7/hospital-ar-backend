package com.hospitalar.backend.controller.rest;

import com.hospitalar.backend.business.domain.enumeration.DocumentCategory;
import com.hospitalar.backend.business.logic.dto.ClinicalHistoryEntryDTO;
import com.hospitalar.backend.business.logic.dto.DocumentContentDTO;
import com.hospitalar.backend.business.logic.dto.PatientDocumentDTO;
import com.hospitalar.backend.business.logic.dto.PatientRecordDTO;
import com.hospitalar.backend.business.logic.service.ClinicalHistoryPdf;
import com.hospitalar.backend.business.logic.service.PatientRecordFacadeService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients/{patientId}")
public class PatientRecordRestController {
    private final PatientRecordFacadeService patientRecordFacadeService;
    private final ClinicalHistoryPdf clinicalHistoryPdf;

    public PatientRecordRestController(PatientRecordFacadeService patientRecordFacadeService,
                                       ClinicalHistoryPdf clinicalHistoryPdf) {
        this.patientRecordFacadeService = patientRecordFacadeService;
        this.clinicalHistoryPdf = clinicalHistoryPdf;
    }

    @GetMapping("/clinical-history")
    public ResponseEntity<PatientRecordDTO> registro(@PathVariable UUID patientId) {
        return ResponseEntity.ok(patientRecordFacadeService.registro(patientId));
    }

    @PostMapping("/clinical-history/entries")
    public ResponseEntity<ClinicalHistoryEntryDTO> agregarEntrada(@PathVariable UUID patientId,
                                                                  @Valid @RequestBody ClinicalHistoryEntryDTO dto) {
        return new ResponseEntity<>(patientRecordFacadeService.agregarEntrada(patientId, dto), HttpStatus.CREATED);
    }

    @GetMapping("/documents")
    public ResponseEntity<List<PatientDocumentDTO>> documentos(@PathVariable UUID patientId) {
        return ResponseEntity.ok(patientRecordFacadeService.documentos(patientId));
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PatientDocumentDTO> subirDocumento(@PathVariable UUID patientId, @RequestParam MultipartFile file,
                                                             @RequestParam(defaultValue = "OTHER") DocumentCategory category,
                                                             @RequestParam(defaultValue = "") String description) {
        return new ResponseEntity<>(patientRecordFacadeService.subirDocumento(patientId, file, category, description),
                HttpStatus.CREATED);
    }

    @GetMapping("/documents/{documentId}/content")
    public ResponseEntity<byte[]> contenidoDocumento(@PathVariable UUID patientId, @PathVariable UUID documentId,
                                                     @RequestParam(defaultValue = "false") boolean download) {
        DocumentContentDTO archivo = patientRecordFacadeService.contenidoDocumento(patientId, documentId);
        return binario(archivo.getBytes(), archivo.getMediaType(), archivo.getFileName(), download);
    }

    @GetMapping(value = "/clinical-history.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable UUID patientId, @RequestParam(defaultValue = "false") boolean download) {
        byte[] pdf = clinicalHistoryPdf.create(patientRecordFacadeService.registro(patientId));
        return binario(pdf, MediaType.APPLICATION_PDF_VALUE, "historia-clinica-" + patientId + ".pdf", download);
    }

    /** Sin caché y sin que el navegador infiera otro tipo: el contenido es clínico. */
    private ResponseEntity<byte[]> binario(byte[] bytes, String mediaType, String nombre, boolean descarga) {
        ContentDisposition disposicion = (descarga ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(nombre, StandardCharsets.UTF_8).build();
        String tipo = mediaType.equals("text/plain") ? "text/plain;charset=UTF-8" : mediaType;
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(tipo)).contentLength(bytes.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString()).header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff").body(bytes);
    }
}
