package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.ContratoDao;
import com.vulnfollowup.backend.dao.ProveedorDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dto.ActivoDto;
import com.vulnfollowup.backend.modelo.Activo;
import com.vulnfollowup.backend.modelo.Contrato;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetAddress;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de negocio para la gestión del inventario de activos tecnológicos.
 * Implementa el principio de Capas Cerradas: valida reglas de dominio, formato IP ({@code INET}),
 * integridad referencial y expone exclusivamente objetos {@link ActivoDto} al controlador REST.
 */
@Service
public class ActivoService {

    //Valores permitidos en la columna 'criticidad' segun la restriccion CHECK de V002
    private static final Set<String> CRITICIDADES_VALIDAS = Set.of("BAJA", "MEDIA", "ALTA", "CRITICA");

    //Valores permitidos en la columna 'tipo_activo' segun la restriccion CHECK de V002
    private static final Set<String> TIPOS_ACTIVO_VALIDOS = Set.of(
            "SERVIDOR", "ESTACION_TRABAJO", "DISPOSITIVO_RED", "BASE_DATOS",
            "APLICACION_WEB", "SERVICIO_CLOUD", "OTRO"
    );

    private final ActivoDao activoDao;
    private final UsuarioDao usuarioDao;
    private final ProveedorDao proveedorDao;
    private final ContratoDao contratoDao;

    //Inyeccion de dependencias por constructor de los DAOs necesarios para validar FKs
    public ActivoService(ActivoDao activoDao,
                         UsuarioDao usuarioDao,
                         ProveedorDao proveedorDao,
                         ContratoDao contratoDao) {
        this.activoDao = activoDao;
        this.usuarioDao = usuarioDao;
        this.proveedorDao = proveedorDao;
        this.contratoDao = contratoDao;
    }

    /**
     * Recupera todos los activos del inventario registrados en base de datos.
     *
     * @return lista completa de {@link ActivoDto}.
     */
    public List<ActivoDto> findAll() {
        return activoDao.findAll().stream()
                .map(ActivoDto::fromEntity)
                .toList();
    }

    /**
     * Busca un activo tecnológico por su clave primaria.
     *
     * @param id identificador del activo.
     * @return {@link Optional} con el {@link ActivoDto} encontrado, o vacío si no existe.
     */
    public Optional<ActivoDto> findById(Long id) {
        return activoDao.findById(id)
                .map(ActivoDto::fromEntity);
    }

    /**
     * Filtra los activos por su nivel de criticidad ({@code BAJA}, {@code MEDIA}, {@code ALTA}, {@code CRITICA}).
     *
     * @param criticidad nivel de criticidad solicitado (se normaliza a mayúsculas).
     * @return lista de {@link ActivoDto} que cumplen el nivel de criticidad.
     * @throws ResponseStatusException con {@code 400 Bad Request} si {@code criticidad} está vacía o no es válida.
     */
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

    /**
     * Crea y persiste un nuevo activo validando tipo de activo, criticidad, IP literal ({@code INET}),
     * unicidad de {@code codigoInventario} y existencia/coherencia de claves foráneas.
     *
     * @param dto datos de entrada del activo a crear.
     * @return {@link ActivoDto} persistido con su identificador y marcas temporales generadas.
     * @throws ResponseStatusException {@code 400 Bad Request} por datos inválidos o contrato de otro proveedor,
     *                                 {@code 404 Not Found} si falta responsable/proveedor/contrato, o {@code 409 Conflict} si el código existe.
     */
    public ActivoDto crearActivo(ActivoDto dto) {
        Activo normalizado = validarYPrepararActivo(dto, null);
        Activo guardado = activoDao.save(normalizado);
        return ActivoDto.fromEntity(guardado);
    }

    /**
     * Actualiza un activo existente conservando su identificador y fecha de creación.
     *
     * @param id clave primaria del activo a actualizar.
     * @param dto nuevos valores validados para el activo.
     * @return {@link ActivoDto} actualizado en PostgreSQL.
     * @throws ResponseStatusException {@code 400 Bad Request} por datos inválidos, {@code 404 Not Found} si el activo o FKs no existen,
     *                                 o {@code 409 Conflict} si el {@code codigoInventario} entra en colisión con otro activo.
     */
    public ActivoDto actualizarActivo(Long id, ActivoDto dto) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del activo es obligatorio.");
        }
        Activo existente = activoDao.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El activo con ID " + id + " no existe."));

        Activo actualizado = validarYPrepararActivo(dto, id);
        actualizado.setId(existente.getId());
        actualizado.setCreadoEn(existente.getCreadoEn());

        Activo guardado = activoDao.save(actualizado);
        return ActivoDto.fromEntity(guardado);
    }

    /**
     * Desactiva lógicamente un activo ({@code activo = FALSE}) preservando su historial de hallazgos.
     *
     * @param id clave primaria del activo a desactivar.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code id} es nulo o {@code 404 Not Found} si no existe.
     */
    public void desactivarActivo(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del activo es obligatorio.");
        }
        activoDao.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El activo con ID " + id + " no existe."));

        boolean desactivado = activoDao.desactivar(id);
        if (!desactivado) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se pudo desactivar el activo con ID " + id);
        }
    }

    /**
     * Método puente de persistencia que delega en {@link #crearActivo(ActivoDto)} o {@link #actualizarActivo(Long, ActivoDto)}
     * según si el DTO incluye o no identificador.
     *
     * @param dto datos del activo a crear o actualizar.
     * @return {@link ActivoDto} resultante tras la operación.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code dto} es nulo o inválido.
     */
    public ActivoDto save(ActivoDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del activo no pueden ser nulos.");
        }
        return (dto.id() == null) ? crearActivo(dto) : actualizarActivo(dto.id(), dto);
    }

    private Activo validarYPrepararActivo(ActivoDto dto, Long idActual) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del activo son obligatorios.");
        }
        if (dto.nombre() == null || dto.nombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del activo es obligatorio.");
        }
        if (dto.tipoActivo() == null || dto.tipoActivo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El tipo de activo es obligatorio. Valores permitidos: " + TIPOS_ACTIVO_VALIDOS);
        }

        String tipoNormalizado = dto.tipoActivo().trim().toUpperCase();
        if (!TIPOS_ACTIVO_VALIDOS.contains(tipoNormalizado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tipo de activo '" + tipoNormalizado + "' no valido. Valores permitidos: " + TIPOS_ACTIVO_VALIDOS);
        }

        String criticidadNormalizada = (dto.criticidad() != null && !dto.criticidad().isBlank())
                ? dto.criticidad().trim().toUpperCase()
                : "MEDIA";
        if (!CRITICIDADES_VALIDAS.contains(criticidadNormalizada)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Criticidad '" + criticidadNormalizada + "' no valida. Valores permitidos: " + CRITICIDADES_VALIDAS);
        }

        //Validacion estricta de IPv4/IPv6 sin resolucion DNS usando InetAddress.ofLiteral (Java 22+)
        String ipLimpia = null;
        if (dto.direccionIp() != null && !dto.direccionIp().isBlank()) {
            ipLimpia = dto.direccionIp().trim();
            try {
                InetAddress.ofLiteral(ipLimpia);
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La direccion IP '" + ipLimpia + "' no tiene un formato IPv4 o IPv6 valido.");
            }
        }

        //Unicidad de codigo_inventario (si viene informado)
        String codigoLimpio = null;
        if (dto.codigoInventario() != null && !dto.codigoInventario().isBlank()) {
            codigoLimpio = dto.codigoInventario().trim();
            Optional<Activo> duplicado = activoDao.findByCodigoInventario(codigoLimpio);
            if (duplicado.isPresent() && (idActual == null || !duplicado.get().getId().equals(idActual))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ya existe un activo registrado con el codigo de inventario: " + codigoLimpio);
            }
        }

        //Validacion de existencia de claves foraneas opcionales y coherencia proveedor <-> contrato
        if (dto.responsableId() != null) {
            usuarioDao.findById(dto.responsableId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El usuario responsable con ID " + dto.responsableId() + " no existe."));
        }
        if (dto.proveedorId() != null) {
            proveedorDao.findById(dto.proveedorId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El proveedor con ID " + dto.proveedorId() + " no existe."));
        }
        if (dto.contratoId() != null) {
            Contrato contrato = contratoDao.findById(dto.contratoId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El contrato con ID " + dto.contratoId() + " no existe."));
            if (dto.proveedorId() != null && !contrato.getProveedorId().equals(dto.proveedorId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El contrato con ID " + dto.contratoId() + " pertenece al proveedor " +
                                contrato.getProveedorId() + ", no al proveedor " + dto.proveedorId() + ".");
            }
        }

        Activo entidad = dto.toEntity();
        entidad.setNombre(dto.nombre().trim());
        entidad.setCodigoInventario(codigoLimpio);
        entidad.setTipoActivo(tipoNormalizado);
        entidad.setDireccionIp(ipLimpia);
        entidad.setFqdn(dto.fqdn() != null ? dto.fqdn().trim() : null);
        entidad.setUbicacion(dto.ubicacion() != null ? dto.ubicacion().trim() : null);
        entidad.setCriticidad(criticidadNormalizada);
        return entidad;
    }
}
