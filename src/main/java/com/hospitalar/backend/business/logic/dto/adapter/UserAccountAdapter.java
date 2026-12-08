package com.hospitalar.backend.business.logic.dto.adapter;

import com.hospitalar.backend.business.domain.entity.UserAccount;
import com.hospitalar.backend.business.logic.dto.UserAccountDTO;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class UserAccountAdapter extends BaseAdapter<UserAccount, UserAccountDTO> {
    /** El identificador externo lo asigna UserAccountService al crear la identidad. */
    @Override
    public UserAccount toEntity(UserAccountDTO dto) {
        if (dto == null) return null;
        return new UserAccount(null, dto.getUsername(), dto.getDisplayName(),
                dto.getRoles() == null ? Set.of() : dto.getRoles());
    }

    @Override
    public UserAccountDTO toDTO(UserAccount entidad) {
        if (entidad == null) return null;
        return UserAccountDTO.builder().id(entidad.getId()).version(entidad.getVersion())
                .username(entidad.getUsername()).displayName(entidad.getDisplayName())
                .enabled(entidad.isEnabled()).roles(Set.copyOf(entidad.getRoles())).build();
    }

    /** El nombre de usuario no se modifica. */
    @Override
    public void actualizarEntidad(UserAccount usuario, UserAccountDTO dto) {
        usuario.setDisplayName(dto.getDisplayName());
        usuario.setEnabled(dto.isEnabled());
        usuario.getRoles().clear();
        usuario.getRoles().addAll(dto.getRoles());
    }
}
