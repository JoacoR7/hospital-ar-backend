package com.hospitalar.backend.business.logic.dto;

import com.hospitalar.backend.business.domain.enumeration.HistoryEntryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class ClinicalHistoryEntryDTO extends BaseDTO {
    @NotBlank
    @Size(max = 160)
    private String title;
    @NotBlank
    @Size(max = 20000)
    private String body;
    /** Opcional al agregar: si no se informa se usa el momento de la carga. */
    @PastOrPresent
    private Instant occurredAt;
    private String authorName;
    private Instant createdAt;
    private HistoryEntryType entryType;
}
