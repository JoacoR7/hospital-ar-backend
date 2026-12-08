package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PatientDocumentServiceTest {
    @Test
    void namesCannotContainPathsOrHeaderControlCharacters() {
        assertThat(PatientDocumentService.safeName("C:\\fakepath\\estudio.pdf")).isEqualTo("estudio.pdf");
        assertThat(PatientDocumentService.safeName("../../historia\r\n.pdf")).isEqualTo("historia.pdf");
    }

    @Test
    void mediaTypeComesFromContentAndAllowedExtension() {
        assertThat(PatientDocumentService.detectType("historia.pdf", "%PDF-1.7\n".getBytes())).isEqualTo("application/pdf");
        assertThat(PatientDocumentService.detectType("nota.txt", "Información clínica".getBytes(StandardCharsets.UTF_8)))
                .isEqualTo("text/plain");
        assertThatThrownBy(() -> PatientDocumentService.detectType("falso.pdf", "<html>contenido</html>".getBytes()))
                .isInstanceOf(ErrorServiceException.class).extracting("code").isEqualTo("UNSUPPORTED_FILE");
        assertThatThrownBy(() -> PatientDocumentService.detectType("script.html", "%PDF-1.7".getBytes()))
                .isInstanceOf(ErrorServiceException.class);
    }
}
