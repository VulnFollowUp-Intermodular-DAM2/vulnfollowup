package com.vulnfollowup.backend.controller;

//Controlador REST que gestiona la deteccion y ciclo de vida de hallazgos
import com.vulnfollowup.backend.dto.HallazgoRequestDto;
import com.vulnfollowup.backend.dto.HallazgoResponseDto;
import com.vulnfollowup.backend.servicio.HallazgoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para la gestion de hallazgos de seguridad (/api/v1/hallazgos).
 *
 * Cumple estrictamente con el principio de Capas Cerradas:
 * - Se comunica exclusivamente con 'HallazgoService'.
 * - Recibe 'HallazgoRequestDto' y emite 'HallazgoResponseDto'.
 * - No conoce ni invoca directamente a la capa DAO.
 */
@RestController
@RequestMapping("/api/v1/hallazgos")
public class HallazgoController {

    private final HallazgoService hallazgoService;

    //Inyeccion de dependencias por constructor del servicio de hallazgos
    public HallazgoController(HallazgoService hallazgoService) {
        this.hallazgoService = hallazgoService;
    }

    /**
     * Lista todos los hallazgos o los filtra por su estado de ciclo de vida ({@code GET /api/v1/hallazgos}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param estado filtro opcional de estado ({@code ABIERTO}, {@code EN_REMEDIACION}, {@code RESUELTO}, {@code CERRADO}).
     * @return respuesta {@code 200 OK} con la lista de {@link HallazgoResponseDto} enriquecidos.
     */
    @GetMapping
    public ResponseEntity<List<HallazgoResponseDto>> listarHallazgos(
            @RequestParam(required = false) String estado) {
        if (estado != null && !estado.isBlank()) {
            return ResponseEntity.ok(hallazgoService.findByEstado(estado));
        }
        return ResponseEntity.ok(hallazgoService.findAll());
    }

    /**
     * Transiciona el estado de un hallazgo validando el flujo permitido ({@code PATCH /api/v1/hallazgos/{id}/estado}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}. Acepta el nuevo estado como parámetro
     * de consulta {@code ?estado=...} o dentro del cuerpo JSON {@link HallazgoRequestDto}.
     * </p>
     *
     * @param id clave primaria del hallazgo a transicionar.
     * @param estado nuevo estado opcional pasado por query param.
     * @param body cuerpo JSON opcional con el campo {@code estado} cuando no viene como query param.
     * @return respuesta {@code 200 OK} con el {@link HallazgoResponseDto} actualizado.
     */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<HallazgoResponseDto> actualizarEstado(
            @PathVariable Long id,
            @RequestParam(required = false) String estado,
            @RequestBody(required = false) HallazgoRequestDto body) {
        String estadoObjetivo = (estado != null && !estado.isBlank())
                ? estado
                : (body != null ? body.estado() : null);
        return ResponseEntity.ok(hallazgoService.actualizarEstado(id, estadoObjetivo));
    }

    /**
     * Obtiene un hallazgo concreto por su identificador único ({@code GET /api/v1/hallazgos/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria del hallazgo consultado.
     * @return respuesta {@code 200 OK} con el {@link HallazgoResponseDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<HallazgoResponseDto> obtenerHallazgoPorId(@PathVariable Long id) {
        return hallazgoService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Lista todos los hallazgos vinculados a un activo tecnológico ({@code GET /api/v1/hallazgos/activo/{activoId}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param activoId identificador del activo cuyos hallazgos se consultan.
     * @return respuesta {@code 200 OK} con los hallazgos asociados al activo.
     */
    @GetMapping("/activo/{activoId}")
    public ResponseEntity<List<HallazgoResponseDto>> listarHallazgosPorActivo(@PathVariable Long activoId) {
        return ResponseEntity.ok(hallazgoService.findByActivoId(activoId));
    }

    /**
     * Registra un nuevo hallazgo de seguridad vinculando activo y vulnerabilidad ({@code POST /api/v1/hallazgos}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}.
     * </p>
     *
     * @param requestDto datos del nuevo hallazgo a registrar.
     * @return respuesta {@code 201 Created} con el {@link HallazgoResponseDto} persistido.
     */
    @PostMapping
    public ResponseEntity<HallazgoResponseDto> crearHallazgo(@RequestBody HallazgoRequestDto requestDto) {
        HallazgoResponseDto creado = hallazgoService.crearHallazgo(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}

