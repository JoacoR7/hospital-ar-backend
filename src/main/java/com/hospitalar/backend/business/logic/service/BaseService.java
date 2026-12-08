package com.hospitalar.backend.business.logic.service;

import com.hospitalar.backend.business.domain.entity.BaseEntity;
import com.hospitalar.backend.business.logic.dto.BaseDTO;
import com.hospitalar.backend.business.logic.dto.adapter.BaseAdapter;
import com.hospitalar.backend.business.logic.error.ErrorServiceException;
import com.hospitalar.backend.business.logic.util.ControlVersion;
import com.hospitalar.backend.business.persistence.repository.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Casos de uso genéricos de alta, modificación, baja lógica y consulta. Cada servicio los personaliza con
 * los hooks (validar, preAlta, postAlta, preModificacion, postModificacion, preBaja, postBaja) o
 * sobrescribiendo el método público cuando el caso de uso es distinto.
 */
@Transactional(rollbackFor = Exception.class)
public abstract class BaseService<T extends BaseEntity, D extends BaseDTO> {

    protected final BaseRepository<T> repository;
    protected final BaseAdapter<T, D> adaptador;

    protected BaseService(BaseRepository<T> repository, BaseAdapter<T, D> adaptador) {
        this.repository = repository;
        this.adaptador = adaptador;
    }

    public D alta(D dto) {
        T entidad = adaptador.toEntity(dto);
        entidad.setEliminado(false);
        validar(BaseUseCaseService.ALTA, entidad);
        preAlta(entidad);
        T guardada = repository.saveAndFlush(entidad);
        postAlta(guardada);
        return aDTO(guardada);
    }

    public D modificar(UUID id, D dto) {
        T entidad = obtenerEntidad(id);
        ControlVersion.verificar(entidad.getVersion(), dto.getVersion());
        preModificacion(entidad, dto);
        adaptador.actualizarEntidad(entidad, dto);
        validar(BaseUseCaseService.MODIFICACION, entidad);
        T guardada = repository.saveAndFlush(entidad);
        postModificacion(guardada);
        return aDTO(guardada);
    }

    public void baja(UUID id, Long version) {
        T entidad = obtenerEntidad(id);
        ControlVersion.verificar(entidad.getVersion(), version);
        validar(BaseUseCaseService.BAJA, entidad);
        preBaja(entidad);
        entidad.setEliminado(true);
        repository.save(entidad);
        postBaja(entidad);
    }

    @Transactional(readOnly = true)
    public D obtener(UUID id) {
        return aDTO(obtenerEntidad(id));
    }

    @Transactional(readOnly = true)
    public Page<D> listar(Pageable pageable) {
        return repository.findByEliminadoFalse(pageable).map(this::aDTO);
    }

    protected T obtenerEntidad(UUID id) {
        return repository.findByIdAndEliminadoFalse(id)
                .orElseThrow(() -> ErrorServiceException.noEncontrado(mensajeNoEncontrada()));
    }

    protected String mensajeNoEncontrada() {
        return "Entidad no encontrada o eliminada";
    }

    /** Conversión usada por los casos de uso; un servicio la sobrescribe si el DTO depende del usuario. */
    protected D aDTO(T entidad) {
        return adaptador.toDTO(entidad);
    }

    protected void validar(BaseUseCaseService useCase, T entidad) {}
    protected void preAlta(T entidad) {}
    protected void postAlta(T entidad) {}
    /** Se ejecuta antes de copiar el DTO, para comparar el estado actual con el pedido. */
    protected void preModificacion(T entidad, D dto) {}
    protected void postModificacion(T entidad) {}
    protected void preBaja(T entidad) {}
    protected void postBaja(T entidad) {}

    /** Acceso de otros servicios a la entidad, sin filtrar las eliminadas: cada uno aplica su filtro y mensaje. */
    @Transactional(readOnly = true)
    public Optional<T> buscarEntidad(UUID id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public long contarTodas() {
        return repository.count();
    }

    /** Persistencia interna de entidades preparadas y validadas por los casos de uso. */
    public <S extends T> S guardarEntidad(S entidad) {
        return repository.save(entidad);
    }
}
