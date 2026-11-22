package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dto.HallazgoRequestDto;
import com.vulnfollowup.backend.dto.HallazgoResponseDto;
import com.vulnfollowup.backend.modelo.Activo;
import com.vulnfollowup.backend.modelo.Hallazgo;
import com.vulnfollowup.backend.modelo.Vulnerabilidad;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de negocio para la gestion del ciclo de vida de los hallazgos de seguridad.
 * Coordina las comprobaciones entre las tablas 'hallazgos', 'activos' y 'vulnerabilidades',
 * garantizando la integridad referencial, las transiciones de estado validas y la atomicidad JDBC.
 */
@Service
public class HallazgoService {

    //Conjunto de estados validos segun la restriccion CHECK de PostgreSQL (V003)
    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            "ABIERTO", "EN_REVISION", "EN_REMEDIACION", "RESUELTO", "FALSO_POSITIVO", "RIESGO_ACEPTADO"
    );

    //Conjunto de prioridades validas segun la restriccion CHECK de PostgreSQL (V003)
    private static final Set<String> PRIORIDADES_VALIDAS = Set.of(
            "BAJA", "MEDIA", "ALTA", "URGENTE"
    );

    //Grafo de transiciones permitidas en el ciclo de vida del hallazgo (Semana 3)
    private static final Map<String, Set<String>> TRANSICIONES_VALIDAS = Map.of(
            "ABIERTO", Set.of("EN_REVISION", "EN_REMEDIACION", "FALSO_POSITIVO", "RIESGO_ACEPTADO"),
            "EN_REVISION", Set.of("ABIERTO", "EN_REMEDIACION", "FALSO_POSITIVO", "RIESGO_ACEPTADO"),
            "EN_REMEDIACION", Set.of("RESUELTO", "EN_REVISION", "RIESGO_ACEPTADO"),
            "RESUELTO", Set.of("ABIERTO"),
            "FALSO_POSITIVO", Set.of("ABIERTO"),
            "RIESGO_ACEPTADO", Set.of("ABIERTO", "EN_REMEDIACION")
    );

    private final DataSource dataSource;
    private final HallazgoDao hallazgoDao;
    private final ActivoDao activoDao;
    private final VulnerabilidadDao vulnerabilidadDao;

    //Inyeccion de dependencias por constructor del DataSource y los DAOs necesarios
    public HallazgoService(DataSource dataSource, HallazgoDao hallazgoDao, ActivoDao activoDao, VulnerabilidadDao vulnerabilidadDao) {
        this.dataSource = dataSource;
        this.hallazgoDao = hallazgoDao;
        this.activoDao = activoDao;
        this.vulnerabilidadDao = vulnerabilidadDao;
    }

    //Recupera todos los hallazgos registrados y los enriquece con datos legibles del activo y la vulnerabilidad
    public List<HallazgoResponseDto> findAll() {
        return hallazgoDao.findAll().stream()
                .map(this::enriquecerDto)
                .toList();
    }

    //Busca un hallazgo por su identificador primario
    public Optional<HallazgoResponseDto> findById(Long id) {
        return hallazgoDao.findById(id)
                .map(this::enriquecerDto);
    }

    //Recupera todos los hallazgos asociados a un activo especifico
    public List<HallazgoResponseDto> findByActivoId(Long activoId) {
        if (activoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del activo no puede ser nulo.");
        }
        //Verificamos previamente que el activo exista
        activoDao.findById(activoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El activo con ID " + activoId + " no existe."));

        return hallazgoDao.findByActivoId(activoId).stream()
                .map(this::enriquecerDto)
                .toList();
    }

    //Filtra todos los hallazgos registrados segun su estado en el ciclo de vida (?estado=...)
    public List<HallazgoResponseDto> findByEstado(String estado) {
        String estadoNormalizado = validarYNormalizarEstado(estado);
        return hallazgoDao.findByEstado(estadoNormalizado).stream()
                .map(this::enriquecerDto)
                .toList();
    }

    //Ejecuta la transicion controlada del estado de un hallazgo dentro de una transaccion JDBC explicita
    public HallazgoResponseDto actualizarEstado(Long hallazgoId, String nuevoEstado) {
        if (hallazgoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del hallazgo es obligatorio.");
        }
        String estadoDestino = validarYNormalizarEstado(nuevoEstado);

        try (Connection conn = dataSource.getConnection()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                actualizarEstadoEnTransaccion(conn, hallazgoId, estadoDestino);
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error transaccional al actualizar el estado del hallazgo.", ex);
            } finally {
                conn.setAutoCommit(autoCommitPrevio);
            }
        } catch (SQLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error JDBC al gestionar la transaccion de cambio de estado del hallazgo.", e);
        }

        return hallazgoDao.findById(hallazgoId)
                .map(this::enriquecerDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontro el hallazgo tras actualizar su estado (ID: " + hallazgoId + ")."));
    }

    //Metodo coordinador transaccional: valida y aplica la transicion usando una Connection ya abierta
    public String actualizarEstadoEnTransaccion(Connection conn, Long hallazgoId, String nuevoEstado) throws SQLException {
        if (hallazgoId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del hallazgo es obligatorio.");
        }
        String estadoDestino = validarYNormalizarEstado(nuevoEstado);

        Hallazgo hallazgo = hallazgoDao.findById(conn, hallazgoId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El hallazgo con ID " + hallazgoId + " no existe."));

        String estadoActual = hallazgo.getEstado();
        if (estadoDestino.equals(estadoActual)) {
            return estadoActual;
        }

        Set<String> permitidos = TRANSICIONES_VALIDAS.getOrDefault(estadoActual, Set.of());
        if (!permitidos.contains(estadoDestino)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transicion de estado no permitida de '" + estadoActual + "' a '" + estadoDestino +
                            "'. Transiciones validas desde '" + estadoActual + "': " + permitidos);
        }

        boolean actualizado = hallazgoDao.actualizarEstado(conn, hallazgoId, estadoDestino);
        if (!actualizado) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No se pudo actualizar el estado del hallazgo con ID " + hallazgoId);
        }
        return estadoDestino;
    }

    //Metodo auxiliar para validar y normalizar un estado segun las restricciones CHECK de V003
    private String validarYNormalizarEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estado del hallazgo no puede estar vacio. Estados permitidos: " + ESTADOS_VALIDOS);
        }
        String normalizado = estado.trim().toUpperCase();
        if (!ESTADOS_VALIDOS.contains(normalizado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estado '" + normalizado + "' no es valido. Estados permitidos: " + ESTADOS_VALIDOS);
        }
        return normalizado;
    }

    //Registra un nuevo hallazgo validando existencia previa de activo y vulnerabilidad, y unicidad del par
    public HallazgoResponseDto crearHallazgo(HallazgoRequestDto requestDto) {
        if (requestDto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del hallazgo no pueden ser nulos.");
        }

        //Validacion de campos clave obligatorios
        if (requestDto.getActivoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'activoId' es obligatorio.");
        }
        if (requestDto.getVulnerabilidadId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'vulnerabilidadId' es obligatorio.");
        }

        //1. Validar que el activo exista realmente en PostgreSQL (devuelve 404 si no existe)
        Activo activo = activoDao.findById(requestDto.getActivoId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El activo con ID " + requestDto.getActivoId() + " no fue encontrado en el inventario."));

        //2. Validar que la vulnerabilidad exista en PostgreSQL (devuelve 404 si no existe)
        Vulnerabilidad vuln = vulnerabilidadDao.findById(requestDto.getVulnerabilidadId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "La vulnerabilidad con ID " + requestDto.getVulnerabilidadId() + " no existe en el catalogo."));

        //3. Validar la restriccion de unicidad uq_hallazgo_activo_vulnerabilidad (devuelve 409 Conflict si ya existe)
        if (hallazgoDao.findByActivoIdAndVulnerabilidadId(requestDto.getActivoId(), requestDto.getVulnerabilidadId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un hallazgo registrado para el activo '" + activo.getNombre() +
                            "' (ID: " + activo.getId() + ") y la vulnerabilidad '" + vuln.getCveId() + "' (ID: " + vuln.getId() + ").");
        }

        //4. Validar estado (si no se proporciona se asigna 'ABIERTO' por defecto)
        String estado = (requestDto.getEstado() != null && !requestDto.getEstado().isBlank())
                ? requestDto.getEstado().trim().toUpperCase()
                : "ABIERTO";

        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estado '" + estado + "' no es valido. Estados permitidos: " + ESTADOS_VALIDOS);
        }

        //5. Validar prioridad (si no se proporciona se asigna 'MEDIA' por defecto)
        String prioridad = (requestDto.getPrioridad() != null && !requestDto.getPrioridad().isBlank())
                ? requestDto.getPrioridad().trim().toUpperCase()
                : "MEDIA";

        if (!PRIORIDADES_VALIDAS.contains(prioridad)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La prioridad '" + prioridad + "' no es valida. Prioridades permitidas: " + PRIORIDADES_VALIDAS);
        }

        //Construccion de la entidad de dominio y persistencia mediante JDBC puro
        Hallazgo hallazgo = new Hallazgo();
        hallazgo.setActivoId(requestDto.getActivoId());
        hallazgo.setVulnerabilidadId(requestDto.getVulnerabilidadId());
        hallazgo.setEstado(estado);
        hallazgo.setPrioridad(prioridad);
        hallazgo.setDetectadoEn(OffsetDateTime.now());
        hallazgo.setAsignadoA(requestDto.getAsignadoA());
        hallazgo.setFechaLimite(requestDto.getFechaLimite());

        Hallazgo guardado = hallazgoDao.save(hallazgo);

        //Devolvemos el DTO enriquecido con el nombre del activo y el CVE de la vulnerabilidad
        return HallazgoResponseDto.fromEntityEnriched(guardado, activo.getNombre(), vuln.getCveId());
    }

    //metodo auxiliar para enriquecer un Hallazgo con los nombres de Activo y CVE de Vulnerabilidad
    private HallazgoResponseDto enriquecerDto(Hallazgo h) {
        String activoNombre = activoDao.findById(h.getActivoId())
                .map(Activo::getNombre)
                .orElse("Activo #" + h.getActivoId());

        String cveId = vulnerabilidadDao.findById(h.getVulnerabilidadId())
                .map(Vulnerabilidad::getCveId)
                .orElse("ID #" + h.getVulnerabilidadId());

        return HallazgoResponseDto.fromEntityEnriched(h, activoNombre, cveId);
    }
}

