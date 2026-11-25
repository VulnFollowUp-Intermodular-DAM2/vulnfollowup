package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dto.ActivoDto;
import com.vulnfollowup.backend.modelo.Activo;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Servicio de negocio para la gestion del inventario de activos tecnologicos.
 * Implementa el principio de capas cerradas: encapsula el acceso a ActivoDao
 * y expone exclusivamente objetos ActivoDto al controlador REST.
 */
@Service
public class ActivoService {

    private final ActivoDao activoDao;

    //Inyeccion de dependencias por constructor del DAO correspondiente
    public ActivoService(ActivoDao activoDao) {
        this.activoDao = activoDao;
    }

    //Recupera todos los activos del inventario y los transforma a DTOs
    public List<ActivoDto> findAll() {
        return activoDao.findAll().stream()
                .map(ActivoDto::fromEntity)
                .toList();
    }

    //Busca un activo por su ID primario y devuelve un Optional de ActivoDto
    public Optional<ActivoDto> findById(Long id) {
        return activoDao.findById(id)
                .map(ActivoDto::fromEntity);
    }

    //Filtra los activos por su clasificacion de criticidad
    public List<ActivoDto> findByCriticidad(String criticidad) {
        return activoDao.findByCriticidad(criticidad).stream()
                .map(ActivoDto::fromEntity)
                .toList();
    }

    //Persiste un nuevo activo o actualiza uno existente a partir de su DTO
    public ActivoDto save(ActivoDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("El DTO del activo no puede ser nulo");
        }
        Activo entidad = dto.toEntity();
        Activo guardado = activoDao.save(entidad);
        return ActivoDto.fromEntity(guardado);
    }
}

