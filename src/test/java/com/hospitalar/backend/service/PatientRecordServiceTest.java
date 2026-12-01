package com.hospitalar.backend.service;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class PatientRecordServiceTest {
    @Test void namesCannotContainPathsOrHeaderControlCharacters() {
        assertThat(PatientRecordService.safeName("C:\\fakepath\\estudio.pdf")).isEqualTo("estudio.pdf");
        assertThat(PatientRecordService.safeName("../../historia\r\n.pdf")).isEqualTo("historia.pdf");
    }
    @Test void mediaTypeComesFromContentAndAllowedExtension() {
        assertThat(PatientRecordService.detectType("historia.pdf","%PDF-1.7\n".getBytes())).isEqualTo("application/pdf");
        assertThat(PatientRecordService.detectType("nota.txt","Información clínica".getBytes(java.nio.charset.StandardCharsets.UTF_8))).isEqualTo("text/plain");
        assertThatThrownBy(() -> PatientRecordService.detectType("falso.pdf","<html>contenido</html>".getBytes()))
            .isInstanceOf(DomainException.class).extracting("code").isEqualTo("UNSUPPORTED_FILE");
        assertThatThrownBy(() -> PatientRecordService.detectType("script.html","%PDF-1.7".getBytes())).isInstanceOf(DomainException.class);
    }
}
