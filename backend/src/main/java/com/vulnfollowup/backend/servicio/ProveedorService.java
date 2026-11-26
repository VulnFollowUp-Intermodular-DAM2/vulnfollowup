package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.ProveedorDao;
import com.vulnfollowup.backend.dto.ProveedorDto;
import com.vulnfollowup.backend.modelo.Proveedor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Servicio de negocio para la gestion de proveedores TIC y clasificacion DORA/SGE.
 * Cumple con la arquitectura de capas cerradas actuando de intermediario
 * entre ProveedorController y ProveedorDao, aplicando validaciones CHECK y UNIQUE de V002.
 */
@Service
public class ProveedorService {

    //Valores permitidos en la columna 'criticidad' segun V002 (chk_proveedores_criticidad)
    private static final Set<String> CRITICIDADES_VALIDAS = Set.of("BAJA", "MEDIA", "ALTA", "CRITICA");

    //Expresion regular compatible con chk_proveedores_email en PostgreSQL (V002)
    private static final Pattern PATRON_EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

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

    //Crea y persiste un nuevo proveedor TIC validando criticidad, email y unicidad de nombre/CIF
    public ProveedorDto crearProveedor(ProveedorDto dto) {
        Proveedor entidad = validarYPrepararProveedor(dto, null);
        Proveedor guardado = proveedorDao.save(entidad);
        return ProveedorDto.fromEntity(guardado);
    }

    //Actualiza un proveedor TIC existente validando existencia (404) y unicidad de nombre/CIF (409)
    public ProveedorDto actualizarProveedor(Integer id, ProveedorDto dto) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del proveedor es obligatorio.");
        }
        Proveedor existente = proveedorDao.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El proveedor con ID " + id + " no existe."));

        Proveedor actualizado = validarYPrepararProveedor(dto, id);
        actualizado.setId(existente.getId());
        actualizado.setCreadoEn(existente.getCreadoEn());

        Proveedor guardado = proveedorDao.save(actualizado);
        return ProveedorDto.fromEntity(guardado);
    }

    //Desactivacion logica (activo = FALSE) para evitar violar ON DELETE RESTRICT de contratos vinculados
    public void desactivarProveedor(Integer id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del proveedor es obligatorio.");
        }
        proveedorDao.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El proveedor con ID " + id + " no existe."));

        boolean desactivado = proveedorDao.desactivar(id);
        if (!desactivado) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se pudo desactivar el proveedor con ID " + id);
        }
    }

    //Metodo puente compatible con llamadas previas: delega en crear o actualizar segun el ID
    public ProveedorDto save(ProveedorDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del proveedor no pueden ser nulos.");
        }
        return (dto.getId() == null) ? crearProveedor(dto) : actualizarProveedor(dto.getId(), dto);
    }

    private Proveedor validarYPrepararProveedor(ProveedorDto dto, Integer idActual) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del proveedor son obligatorios.");
        }
        if (dto.getNombre() == null || dto.getNombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del proveedor es obligatorio.");
        }
        if (dto.getCifNif() == null || dto.getCifNif().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El CIF/NIF del proveedor es obligatorio.");
        }

        String nombreLimpio = dto.getNombre().trim();
        String cifLimpio = dto.getCifNif().trim().toUpperCase();

        String criticidadNormalizada = (dto.getCriticidad() != null && !dto.getCriticidad().isBlank())
                ? dto.getCriticidad().trim().toUpperCase()
                : "MEDIA";
        if (!CRITICIDADES_VALIDAS.contains(criticidadNormalizada)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Criticidad '" + criticidadNormalizada + "' no valida. Valores permitidos: " + CRITICIDADES_VALIDAS);
        }

        String emailLimpio = null;
        if (dto.getEmailContacto() != null && !dto.getEmailContacto().isBlank()) {
            emailLimpio = dto.getEmailContacto().trim();
            if (!PATRON_EMAIL.matcher(emailLimpio).matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El correo de contacto '" + emailLimpio + "' no tiene un formato valido.");
            }
        }

        //Comprobacion de unicidad de nombre y CIF/NIF (409 Conflict)
        Optional<Proveedor> porNombre = proveedorDao.findByNombre(nombreLimpio);
        if (porNombre.isPresent() && (idActual == null || !porNombre.get().getId().equals(idActual))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un proveedor registrado con el nombre: " + nombreLimpio);
        }

        Optional<Proveedor> porCif = proveedorDao.findByCifNif(cifLimpio);
        if (porCif.isPresent() && (idActual == null || !porCif.get().getId().equals(idActual))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un proveedor registrado con el CIF/NIF: " + cifLimpio);
        }

        Proveedor entidad = dto.toEntity();
        entidad.setNombre(nombreLimpio);
        entidad.setCifNif(cifLimpio);
        entidad.setEmailContacto(emailLimpio);
        entidad.setTelefonoContacto(dto.getTelefonoContacto() != null ? dto.getTelefonoContacto().trim() : null);
        entidad.setCriticidad(criticidadNormalizada);
        return entidad;
    }
}
