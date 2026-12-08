package com.hospitalar.backend.business.logic.dto;

import com.hospitalar.backend.business.domain.enumeration.BedStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScanBedDTO {
    private String visibleCode;
    private String sector;
    private String room;
    private BedStatus status;
}
