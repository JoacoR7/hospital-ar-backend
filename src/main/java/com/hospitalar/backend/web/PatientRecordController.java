package com.hospitalar.backend.web;

import com.hospitalar.backend.domain.DocumentCategory;
import com.hospitalar.backend.service.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/v1/patients/{patientId}")
@PreAuthorize("hasAnyRole('ROOT','MEDICO','ENFERMERO')")
public class PatientRecordController {
    private final PatientRecordService records;
    private final ClinicalHistoryPdf pdf;
    public PatientRecordController(PatientRecordService records,ClinicalHistoryPdf pdf) { this.records=records; this.pdf=pdf; }
    @GetMapping("/clinical-history")
    public PatientRecordModels.Record record(@PathVariable UUID patientId,Authentication auth) { return records.record(patientId,auth); }
    @PostMapping("/clinical-history/entries")
    public ResponseEntity<PatientRecordModels.HistoryEntry> add(@PathVariable UUID patientId,@Valid @RequestBody PatientRecordModels.HistoryRequest body,Authentication auth) {
        return ResponseEntity.status(201).body(records.addEntry(patientId,body,auth));
    }
    @GetMapping("/documents")
    public List<PatientRecordModels.Document> list(@PathVariable UUID patientId,Authentication auth) { return records.list(patientId,auth); }
    @PostMapping(value="/documents",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ROOT','MEDICO')")
    public ResponseEntity<PatientRecordModels.Document> upload(@PathVariable UUID patientId,@RequestParam MultipartFile file,
        @RequestParam(defaultValue="OTHER") DocumentCategory category,@RequestParam(defaultValue="") String description,Authentication auth) {
        return ResponseEntity.status(201).body(records.upload(patientId,file,category,description,auth));
    }
    @GetMapping("/documents/{documentId}/content")
    public ResponseEntity<byte[]> content(@PathVariable UUID patientId,@PathVariable UUID documentId,
        @RequestParam(defaultValue="false") boolean download,Authentication auth) {
        var file=records.content(patientId,documentId,auth);
        return binary(file.bytes(),file.mediaType(),file.fileName(),download);
    }
    @GetMapping(value="/clinical-history.pdf",produces=MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('ROOT','MEDICO')")
    public ResponseEntity<byte[]> pdf(@PathVariable UUID patientId,@RequestParam(defaultValue="false") boolean download,Authentication auth) {
        return binary(pdf.create(records.record(patientId,auth)),"application/pdf","historia-clinica-"+patientId+".pdf",download);
    }
    private ResponseEntity<byte[]> binary(byte[] bytes,String mediaType,String name,boolean download) {
        var disposition=(download ? ContentDisposition.attachment() : ContentDisposition.inline()).filename(name,StandardCharsets.UTF_8).build();
        String responseType=mediaType.equals("text/plain") ? "text/plain;charset=UTF-8" : mediaType;
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(responseType)).contentLength(bytes.length)
            .header(HttpHeaders.CONTENT_DISPOSITION,disposition.toString()).header(HttpHeaders.CACHE_CONTROL,"no-store")
            .header("X-Content-Type-Options","nosniff").body(bytes);
    }
}
