package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.ProveedorDao;
import com.vulnfollowup.backend.dto.ProveedorDto;
import com.vulnfollowup.backend.modelo.Proveedor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Servicio de negocio para la gestion de proveedores TIC y clasificacion DORA/SGE.
 * Cumple con la arquitectura de capas cerradas actuando de intermediario
 * entre ProveedorController y ProveedorDao.
 */
@Service
public class ProveedorService {

    private final ProveedorDao proveedorDao;

    //Inyeccion de dependencias por constructor del DAO de proveedores
    public ProveedorService(ProveedorDao proveedorDao) {
        this.proveedorDao = proveedorDao;
    }

    //Recupera todos los proveedores y los mapea a DTOs de salida
    public List<ProveedorDto> findAll() {
        return proveedorDao.findAll().stream()
                .map(ProveedorDto::fromEntity)
                .toList();
    }

    //Busca un proveedor por su ID y lo devuelve envuelto en Optional de ProveedorDto
    public Optional<ProveedorDto> findById(Integer id) {
        return proveedorDao.findById(id)
                .map(ProveedorDto::fromEntity);
    }

    //Guarda un proveedor validando la entidad y retornando el DTO resultante
    public ProveedorDto save(ProveedorDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("El DTO del proveedor no puede ser nulo");
        }
        Proveedor entidad = dto.toEntity();
        Proveedor guardado = proveedorDao.save(entidad);
        return ProveedorDto.fromEntity(guardado);
    }
}

