package com.hospitalar.backend.service;

import com.hospitalar.backend.security.ClinicalAccess;
import org.springframework.security.access.AccessDeniedException;
import com.hospitalar.backend.domain.*;
import com.hospitalar.backend.repository.*;
import com.hospitalar.backend.web.PatientRecordModels;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Service
public class PatientRecordService {
    public static final long MAX_FILE_BYTES=10*1024*1024;
    private final PatientRepository patients;
    private final PatientDocumentRepository documents;
    private final ClinicalHistoryRepository history;
    private final CurrentUserService users;
    private final AuditService audit;
    public PatientRecordService(PatientRepository patients,PatientDocumentRepository documents,
                                ClinicalHistoryRepository history,CurrentUserService users,AuditService audit) {
        this.patients=patients; this.documents=documents; this.history=history; this.users=users; this.audit=audit;
    }
    @Transactional
    public PatientRecordModels.Record record(UUID patientId,Authentication auth) {
        Patient p=requirePatient(patientId);
        boolean full=ClinicalAccess.isFull(auth);
        var result=new PatientRecordModels.Record(p.getId(),p.getGivenName()+" "+p.getFamilyName(),p.getFictionalDocument(),
            p.getBirthDate().toString(),p.getSex(),p.getAdmissionReason(),p.getBaseConditions(),p.getVitalSigns(),
            p.getDailyEvolution(),p.getCurrentTreatment(),p.getIndications(),full ? p.getPositiveStudies() : null,p.getUpdatedAt(),
            history.findByPatient_IdAndEliminadoFalseOrderByOccurredAtDescCreatedAtDesc(patientId).stream()
                .filter(e -> full || e.getEntryType()==HistoryEntryType.NURSING).map(this::entry).toList(),list(patientId,auth),p.getVersion());
        audit.record(users.require(auth),"CLINICAL_HISTORY_READ","PATIENT",patientId,Map.of());
        return result;
    }
    @Transactional(readOnly=true)
    public List<PatientRecordModels.Document> list(UUID patientId,Authentication auth) {
        requirePatient(patientId);
        return documents.findByPatient_IdAndEliminadoFalseOrderByCreatedAtDesc(patientId).stream()
            .filter(d -> visible(d.getCategory(),auth)).map(d ->
            new PatientRecordModels.Document(d.getId(),d.getFileName(),d.getMediaType(),d.getSizeBytes(),d.getCategory(),
                d.getDescription(),d.getCreatedAt(),d.getUploadedByName())).toList();
    }
    @Transactional
    public PatientRecordModels.Document upload(UUID patientId,MultipartFile file,DocumentCategory category,
                                               String description,Authentication auth) {
        Patient p=requirePatient(patientId);
        if(file.isEmpty()) throw error(HttpStatus.BAD_REQUEST,"EMPTY_FILE","El archivo está vacío");
        if(file.getSize()>MAX_FILE_BYTES) throw error(HttpStatus.CONTENT_TOO_LARGE,"FILE_TOO_LARGE","El archivo supera los 10 MB");
        if(description.length()>1000) throw error(HttpStatus.BAD_REQUEST,"INVALID_DESCRIPTION","La descripción supera los 1000 caracteres");
        byte[] bytes;
        try { bytes=file.getBytes(); } catch(IOException ex) { throw error(HttpStatus.BAD_REQUEST,"INVALID_FILE","No se pudo leer el archivo"); }
        String name=safeName(file.getOriginalFilename());
        String mime=detectType(name,bytes);
        UserAccount actor=users.require(auth);
        PatientDocument saved=documents.saveAndFlush(new PatientDocument(p,name,mime,category,description.trim(),
            actor.getId(),actor.getDisplayName(),bytes));
        audit.record(actor,"PATIENT_DOCUMENT_UPLOADED","PATIENT_DOCUMENT",saved.getId(),
            Map.of("patientId",patientId,"sizeBytes",bytes.length,"category",category.name()));
        return list(patientId,auth).stream().filter(d -> d.id().equals(saved.getId())).findFirst().orElseThrow();
    }
    @Transactional
    public PatientRecordModels.Content content(UUID patientId,UUID documentId,Authentication auth) {
        requirePatient(patientId);
        PatientDocument d=documents.findByIdAndPatient_IdAndEliminadoFalse(documentId,patientId)
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND,"DOCUMENT_NOT_FOUND","Archivo no encontrado para este paciente"));
        if(!visible(d.getCategory(),auth)) throw new AccessDeniedException("Categoría no autorizada");
        audit.record(users.require(auth),"PATIENT_DOCUMENT_READ","PATIENT_DOCUMENT",documentId,Map.of("patientId",patientId));
        return new PatientRecordModels.Content(d.getFileName(),d.getMediaType(),d.getContent());
    }
    @Transactional
    public PatientRecordModels.HistoryEntry addEntry(UUID patientId,PatientRecordModels.HistoryRequest request,Authentication auth) {
        Patient p=requirePatient(patientId); UserAccount actor=users.require(auth);
        ClinicalHistoryEntry saved=history.saveAndFlush(new ClinicalHistoryEntry(p,request.title().trim(),request.body().trim(),
            request.occurredAt()==null ? Instant.now() : request.occurredAt(),actor.getId(),actor.getDisplayName(),
            ClinicalAccess.isFull(auth) ? HistoryEntryType.MEDICAL : HistoryEntryType.NURSING));
        audit.record(actor,"CLINICAL_HISTORY_ENTRY_ADDED","PATIENT",patientId,Map.of("entryId",saved.getId()));
        return entry(saved);
    }
    private PatientRecordModels.HistoryEntry entry(ClinicalHistoryEntry e) {
        return new PatientRecordModels.HistoryEntry(e.getId(),e.getTitle(),e.getBody(),e.getOccurredAt(),e.getAuthorName(),e.getCreatedAt(),e.getEntryType());
    }
    /** Enfermería sólo accede a archivos generales; estudios e historia clínica son del equipo médico. */
    private boolean visible(DocumentCategory category,Authentication auth) {
        return category==DocumentCategory.OTHER || ClinicalAccess.isFull(auth);
    }
    private Patient requirePatient(UUID id) { return patients.findByIdAndEliminadoFalse(id)
        .orElseThrow(() -> error(HttpStatus.NOT_FOUND,"PATIENT_NOT_FOUND","Paciente no encontrado")); }
    static String safeName(String raw) {
        String name=raw==null ? "archivo" : raw.replace('\\','/');
        name=name.substring(name.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]","").trim();
        if(name.isBlank() || name.length()>180) throw error(HttpStatus.BAD_REQUEST,"INVALID_FILENAME","Nombre de archivo inválido (máximo 180 caracteres)");
        return name;
    }
    static String detectType(String name,byte[] bytes) {
        String lower=name.toLowerCase(Locale.ROOT);
        if(lower.endsWith(".pdf") && starts(bytes,new byte[]{37,80,68,70,45})) return "application/pdf";
        if(lower.endsWith(".png") && starts(bytes,new byte[]{(byte)137,80,78,71,13,10,26,10})) return "image/png";
        if((lower.endsWith(".jpg") || lower.endsWith(".jpeg")) && starts(bytes,new byte[]{(byte)255,(byte)216,(byte)255})) return "image/jpeg";
        if(lower.endsWith(".txt") && startsText(bytes)) return "text/plain";
        throw error(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"UNSUPPORTED_FILE","Usá archivos PDF, JPG, PNG o TXT válidos");
    }
    private static boolean starts(byte[] bytes,byte[] signature) {
        if(bytes.length<signature.length) return false;
        for(int i=0;i<signature.length;i++) if(bytes[i]!=signature[i]) return false;
        return true;
    }
    private static boolean startsText(byte[] bytes) {
        try { StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)); }
        catch(java.nio.charset.CharacterCodingException ex) { return false; }
        for(byte b:bytes) if(b==0) return false;
        return true;
    }
    private static DomainException error(HttpStatus status,String code,String text) { return new DomainException(status,code,text); }
}
