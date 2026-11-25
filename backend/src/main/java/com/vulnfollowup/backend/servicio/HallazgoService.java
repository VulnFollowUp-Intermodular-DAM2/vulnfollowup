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

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Servicio de negocio para la gestion del ciclo de vida de los hallazgos de seguridad.
 * Coordina las comprobaciones entre las tablas 'hallazgos', 'activos' y 'vulnerabilidades',
 * garantizando la integridad referencial y las reglas del enunciado (estados y unicidad N:M).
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

    private final HallazgoDao hallazgoDao;
    private final ActivoDao activoDao;
    private final VulnerabilidadDao vulnerabilidadDao;

    //Inyeccion de dependencias por constructor de los DAOs necesarios
    public HallazgoService(HallazgoDao hallazgoDao, ActivoDao activoDao, VulnerabilidadDao vulnerabilidadDao) {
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

