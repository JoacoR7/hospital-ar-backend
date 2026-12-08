package com.hospitalar.backend.business.logic.dto.adapter;

import com.hospitalar.backend.business.domain.entity.Bed;
import com.hospitalar.backend.business.logic.dto.BedAdminDTO;
import com.hospitalar.backend.business.logic.dto.BedDTO;
import com.hospitalar.backend.business.logic.dto.QrMetadataDTO;
import com.hospitalar.backend.business.logic.dto.ScanBedDTO;
import org.springframework.stereotype.Component;

@Component
public class BedAdapter extends BaseAdapter<Bed, BedDTO> {
    public static final String QR_PREFIX = "hospitalar://bed/";

    /** El estado inicial siempre es disponible y el QR lo genera BedService. */
    @Override
    public Bed toEntity(BedDTO dto) {
        if (dto == null) return null;
        Bed cama = new Bed();
        cama.setVisibleCode(dto.getVisibleCode());
        cama.setSector(dto.getSector());
        cama.setRoom(dto.getRoom());
        return cama;
    }

    @Override
    public BedDTO toDTO(Bed entidad) {
        if (entidad == null) return null;
        return BedDTO.builder().id(entidad.getId()).version(entidad.getVersion())
                .visibleCode(entidad.getVisibleCode()).sector(entidad.getSector()).room(entidad.getRoom())
                .status(entidad.getStatus()).qrVersion(entidad.getQrVersion()).qrRotatedAt(entidad.getQrRotatedAt())
                .build();
    }

    @Override
    public void actualizarEntidad(Bed cama, BedDTO dto) {
        cama.setVisibleCode(dto.getVisibleCode());
        cama.setSector(dto.getSector());
        cama.setRoom(dto.getRoom());
        if (dto.getStatus() != null) {
            cama.setStatus(dto.getStatus());
        }
    }

    public ScanBedDTO toScanDTO(Bed cama) {
        return ScanBedDTO.builder().visibleCode(cama.getVisibleCode()).sector(cama.getSector())
                .room(cama.getRoom()).status(cama.getStatus()).build();
    }

    public BedAdminDTO toAdminDTO(Bed cama) {
        return BedAdminDTO.builder().bedId(cama.getId()).version(cama.getVersion())
                .qrVersion(cama.getQrVersion()).qrRotatedAt(cama.getQrRotatedAt()).build();
    }

    public QrMetadataDTO toQrMetadataDTO(Bed cama) {
        return QrMetadataDTO.builder().payload(QR_PREFIX + cama.getQrPublicId())
                .version(cama.getQrVersion()).rotatedAt(cama.getQrRotatedAt()).build();
    }
}
