package com.hospitalar.backend.business.logic.dto;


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
public class DocumentContentDTO {
    private String fileName;
    private String mediaType;
    private byte[] bytes;
}
