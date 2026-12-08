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
 * Servicio de negocio para la gestión de proveedores TIC y clasificación DORA/SGE.
 * Cumple con la arquitectura de Capas Cerradas actuando de intermediario
 * entre {@link com.vulnfollowup.backend.controller.ProveedorController} y {@link ProveedorDao},
 * aplicando validaciones {@code CHECK} y {@code UNIQUE} del esquema PostgreSQL.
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

    /**
     * Recupera todos los proveedores TIC registrados y los convierte a DTOs.
     *
     * @return lista completa de {@link ProveedorDto}.
     */
    public List<ProveedorDto> findAll() {
        return proveedorDao.findAll().stream()
                .map(ProveedorDto::fromEntity)
                .toList();
    }

    /**
     * Busca un proveedor TIC por su identificador único.
     *
     * @param id clave primaria del proveedor.
     * @return {@link Optional} con el {@link ProveedorDto} encontrado, o vacío si no existe.
     */
    public Optional<ProveedorDto> findById(Integer id) {
        return proveedorDao.findById(id)
                .map(ProveedorDto::fromEntity);
    }

    /**
     * Crea y persiste un nuevo proveedor TIC validando criticidad, formato de correo y unicidad de nombre y CIF/NIF.
     *
     * @param dto datos de entrada del proveedor TIC.
     * @return {@link ProveedorDto} persistido en base de datos.
     * @throws ResponseStatusException {@code 400 Bad Request} por campos o email inválidos, o {@code 409 Conflict} si nombre o CIF/NIF ya existen.
     */
    public ProveedorDto crearProveedor(ProveedorDto dto) {
        Proveedor entidad = validarYPrepararProveedor(dto, null);
        Proveedor guardado = proveedorDao.save(entidad);
        return ProveedorDto.fromEntity(guardado);
    }

    /**
     * Actualiza un proveedor TIC existente conservando su identificador y marca de creación.
     *
     * @param id clave primaria del proveedor a modificar.
     * @param dto nuevos valores validados para el proveedor.
     * @return {@link ProveedorDto} actualizado en PostgreSQL.
     * @throws ResponseStatusException {@code 400 Bad Request} por datos inválidos, {@code 404 Not Found} si no existe
     *                                 o {@code 409 Conflict} si el nombre o CIF/NIF colisionan con otro proveedor.
     */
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

    /**
     * Desactiva lógicamente un proveedor TIC ({@code activo = FALSE}) para preservar la integridad con contratos vinculados.
     *
     * @param id clave primaria del proveedor a desactivar.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code id} es nulo o {@code 404 Not Found} si no existe.
     */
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

    /**
     * Método puente de persistencia que delega en creación o actualización según exista {@code dto.id()}.
     *
     * @param dto datos del proveedor a guardar.
     * @return {@link ProveedorDto} persistido tras la operación.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code dto} es nulo o contiene datos inválidos.
     */
    public ProveedorDto save(ProveedorDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del proveedor no pueden ser nulos.");
        }
        return (dto.id() == null) ? crearProveedor(dto) : actualizarProveedor(dto.id(), dto);
    }

    private Proveedor validarYPrepararProveedor(ProveedorDto dto, Integer idActual) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del proveedor son obligatorios.");
        }
        if (dto.nombre() == null || dto.nombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del proveedor es obligatorio.");
        }
        if (dto.cifNif() == null || dto.cifNif().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El CIF/NIF del proveedor es obligatorio.");
        }

        String nombreLimpio = dto.nombre().trim();
        String cifLimpio = dto.cifNif().trim().toUpperCase();

        String criticidadNormalizada = (dto.criticidad() != null && !dto.criticidad().isBlank())
                ? dto.criticidad().trim().toUpperCase()
                : "MEDIA";
        if (!CRITICIDADES_VALIDAS.contains(criticidadNormalizada)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Criticidad '" + criticidadNormalizada + "' no valida. Valores permitidos: " + CRITICIDADES_VALIDAS);
        }

        String emailLimpio = null;
        if (dto.emailContacto() != null && !dto.emailContacto().isBlank()) {
            emailLimpio = dto.emailContacto().trim();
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
        entidad.setTelefonoContacto(dto.telefonoContacto() != null ? dto.telefonoContacto().trim() : null);
        entidad.setCriticidad(criticidadNormalizada);
        return entidad;
    }
}
