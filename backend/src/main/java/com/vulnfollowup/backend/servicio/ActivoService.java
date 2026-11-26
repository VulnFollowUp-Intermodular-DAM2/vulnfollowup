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
 * Servicio de negocio para la gestion del inventario de activos tecnologicos.
 * Implementa el principio de capas cerradas: valida reglas de dominio, formato IP (INET),
 * integridad referencial y expone exclusivamente objetos ActivoDto al controlador REST.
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

    //Crea y persiste un nuevo activo validando dominio, IP literal, unicidad y claves foraneas
    public ActivoDto crearActivo(ActivoDto dto) {
        Activo normalizado = validarYPrepararActivo(dto, null);
        Activo guardado = activoDao.save(normalizado);
        return ActivoDto.fromEntity(guardado);
    }

    //Actualiza un activo existente validando existencia previa (404), reglas y unicidad (409)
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

    //Desactivacion logica del activo (activo = FALSE) para preservar historial de hallazgos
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

    //Metodo puente compatible con llamadas previas: delega en crear o actualizar segun el ID
    public ActivoDto save(ActivoDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del activo no pueden ser nulos.");
        }
        return (dto.getId() == null) ? crearActivo(dto) : actualizarActivo(dto.getId(), dto);
    }

    private Activo validarYPrepararActivo(ActivoDto dto, Long idActual) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del activo son obligatorios.");
        }
        if (dto.getNombre() == null || dto.getNombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del activo es obligatorio.");
        }
        if (dto.getTipoActivo() == null || dto.getTipoActivo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El tipo de activo es obligatorio. Valores permitidos: " + TIPOS_ACTIVO_VALIDOS);
        }

        String tipoNormalizado = dto.getTipoActivo().trim().toUpperCase();
        if (!TIPOS_ACTIVO_VALIDOS.contains(tipoNormalizado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tipo de activo '" + tipoNormalizado + "' no valido. Valores permitidos: " + TIPOS_ACTIVO_VALIDOS);
        }

        String criticidadNormalizada = (dto.getCriticidad() != null && !dto.getCriticidad().isBlank())
                ? dto.getCriticidad().trim().toUpperCase()
                : "MEDIA";
        if (!CRITICIDADES_VALIDAS.contains(criticidadNormalizada)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Criticidad '" + criticidadNormalizada + "' no valida. Valores permitidos: " + CRITICIDADES_VALIDAS);
        }

        //Validacion estricta de IPv4/IPv6 sin resolucion DNS usando InetAddress.ofLiteral (Java 22+)
        String ipLimpia = null;
        if (dto.getDireccionIp() != null && !dto.getDireccionIp().isBlank()) {
            ipLimpia = dto.getDireccionIp().trim();
            try {
                InetAddress.ofLiteral(ipLimpia);
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La direccion IP '" + ipLimpia + "' no tiene un formato IPv4 o IPv6 valido.");
            }
        }

        //Unicidad de codigo_inventario (si viene informado)
        String codigoLimpio = null;
        if (dto.getCodigoInventario() != null && !dto.getCodigoInventario().isBlank()) {
            codigoLimpio = dto.getCodigoInventario().trim();
            Optional<Activo> duplicado = activoDao.findByCodigoInventario(codigoLimpio);
            if (duplicado.isPresent() && (idActual == null || !duplicado.get().getId().equals(idActual))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Ya existe un activo registrado con el codigo de inventario: " + codigoLimpio);
            }
        }

        //Validacion de existencia de claves foraneas opcionales y coherencia proveedor <-> contrato
        if (dto.getResponsableId() != null) {
            usuarioDao.findById(dto.getResponsableId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El usuario responsable con ID " + dto.getResponsableId() + " no existe."));
        }
        if (dto.getProveedorId() != null) {
            proveedorDao.findById(dto.getProveedorId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El proveedor con ID " + dto.getProveedorId() + " no existe."));
        }
        if (dto.getContratoId() != null) {
            Contrato contrato = contratoDao.findById(dto.getContratoId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "El contrato con ID " + dto.getContratoId() + " no existe."));
            if (dto.getProveedorId() != null && !contrato.getProveedorId().equals(dto.getProveedorId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El contrato con ID " + dto.getContratoId() + " pertenece al proveedor " +
                                contrato.getProveedorId() + ", no al proveedor " + dto.getProveedorId() + ".");
            }
        }

        Activo entidad = dto.toEntity();
        entidad.setNombre(dto.getNombre().trim());
        entidad.setCodigoInventario(codigoLimpio);
        entidad.setTipoActivo(tipoNormalizado);
        entidad.setDireccionIp(ipLimpia);
        entidad.setFqdn(dto.getFqdn() != null ? dto.getFqdn().trim() : null);
        entidad.setUbicacion(dto.getUbicacion() != null ? dto.getUbicacion().trim() : null);
        entidad.setCriticidad(criticidadNormalizada);
        return entidad;
    }
}
