package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dto.ActivoDto;
import com.vulnfollowup.backend.modelo.Activo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de negocio para la gestion del inventario de activos tecnologicos.
 * Implementa el principio de capas cerradas: encapsula el acceso a ActivoDao
 * y expone exclusivamente objetos ActivoDto al controlador REST.
 */
@Service
public class ActivoService {

    //Valores permitidos en la columna 'criticidad' segun la restriccion CHECK de V002
    private static final Set<String> CRITICIDADES_VALIDAS = Set.of("BAJA", "MEDIA", "ALTA", "CRITICA");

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

    //Filtra los activos por su clasificacion de criticidad validando los valores admitidos
    public List<ActivoDto> findByCriticidad(String criticidad) {
        if (criticidad == null || criticidad.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La criticidad de filtro no puede estar vacia. Valores validos: " + CRITICIDADES_VALIDAS);
        }
        String criticidadNormalizada = criticidad.trim().toUpperCase();
        if (!CRITICIDADES_VALIDAS.contains(criticidadNormalizada)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Criticidad '" + criticidadNormalizada + "' no valida. Valores permitidos: " + CRITICIDADES_VALIDAS);
        }
        return activoDao.findByCriticidad(criticidadNormalizada).stream()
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

