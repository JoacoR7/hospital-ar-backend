package com.hospitalar.backend;

import com.hospitalar.backend.business.logic.service.QrIdentifierService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QrIdentifierServiceTest {
    private final QrIdentifierService service = new QrIdentifierService();

    @Test
    void generatesOpaqueUniqueIdentifiersWith256Bits() {
        String first = service.generate();
        String second = service.generate();
        assertThat(first).hasSize(43).doesNotContain("BED", "patient", "token");
        assertThat(second).isNotEqualTo(first);
    }

    @Test
    void extractsOpaqueIdFromQrUri() {
        assertThat(service.extract("hospitalar://bed/abc_123")).isEqualTo("abc_123");
    }
}
