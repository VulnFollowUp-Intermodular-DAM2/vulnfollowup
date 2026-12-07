package com.vulnfollowup.backend.controller;

//Controlador REST para la gestion de planes de remediacion y doble verificacion
import com.vulnfollowup.backend.dto.RemediacionRequestDto;
import com.vulnfollowup.backend.dto.RemediacionResponseDto;
import com.vulnfollowup.backend.servicio.RemediacionService;
import jakarta.validation.Valid;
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
 * Controlador REST para los planes de remediacion (/api/v1/remediaciones).
 *
 * Cumple estrictamente la arquitectura de Capas Cerradas:
 * - Solo interactua con 'RemediacionService' utilizando DTOs.
 * - No conoce ni invoca interfaces DAO ni modelos POJO de persistencia.
 */
@RestController
@RequestMapping("/api/v1/remediaciones")
public class RemediacionController {

    private final RemediacionService remediacionService;

    public RemediacionController(RemediacionService remediacionService) {
        this.remediacionService = remediacionService;
    }

    /**
     * Lista todas las remediaciones o filtra opcionalmente por hallazgo ({@code GET /api/v1/remediaciones}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param hallazgoId identificador opcional del hallazgo para filtrar sus planes de remediación.
     * @return respuesta {@code 200 OK} con los {@link RemediacionResponseDto} enriquecidos.
     */
    @GetMapping
    public ResponseEntity<List<RemediacionResponseDto>> listarRemediaciones(
            @RequestParam(required = false) Long hallazgoId) {
        if (hallazgoId != null) {
            return ResponseEntity.ok(remediacionService.findByHallazgoId(hallazgoId));
        }
        return ResponseEntity.ok(remediacionService.findAll());
    }

    /**
     * Consulta un plan de remediación por su identificador único ({@code GET /api/v1/remediaciones/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria de la remediación solicitada.
     * @return respuesta {@code 200 OK} con el {@link RemediacionResponseDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<RemediacionResponseDto> obtenerRemediacionPorId(@PathVariable Long id) {
        return remediacionService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Lista los planes de remediación asociados a un hallazgo concreto ({@code GET /api/v1/remediaciones/hallazgo/{hallazgoId}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param hallazgoId identificador del hallazgo consultado.
     * @return respuesta {@code 200 OK} con las remediaciones del hallazgo.
     */
    @GetMapping("/hallazgo/{hallazgoId}")
    public ResponseEntity<List<RemediacionResponseDto>> listarRemediacionesPorHallazgo(
            @PathVariable Long hallazgoId) {
        return ResponseEntity.ok(remediacionService.findByHallazgoId(hallazgoId));
    }

    /**
     * Crea un plan de acción para un hallazgo y transiciona dicho hallazgo a {@code EN_REMEDIACION}
     * ({@code POST /api/v1/remediaciones}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}.
     * </p>
     *
     * @param requestDto datos validados del plan de remediación.
     * @return respuesta {@code 201 Created} con el {@link RemediacionResponseDto} creado.
     */
    @PostMapping
    public ResponseEntity<RemediacionResponseDto> crearRemediacion(
            @Valid @RequestBody RemediacionRequestDto requestDto) {
        RemediacionResponseDto creada = remediacionService.crearRemediacion(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Completa la doble verificación cruzada de una remediación y cierra su hallazgo a {@code RESUELTO}
     * ({@code PATCH /api/v1/remediaciones/{id}/verificar}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}. El verificador se resuelve desde el contexto
     * autenticado con {@code SecurityContextHelper} para garantizar la segregación de funciones.
     * </p>
     *
     * @param id clave primaria de la remediación a verificar.
     * @param verificadoPor identificador opcional de respaldo usado únicamente fuera de contexto HTTP autenticado.
     * @param requestDto cuerpo JSON opcional con {@code verificadoPor} cuando no se envía como query param.
     * @return respuesta {@code 200 OK} con el {@link RemediacionResponseDto} verificado.
     */
    @PatchMapping("/{id}/verificar")
    public ResponseEntity<RemediacionResponseDto> verificarRemediacion(
            @PathVariable Long id,
            @RequestParam(required = false) Long verificadoPor,
            @RequestBody(required = false) RemediacionRequestDto requestDto) {
        Long verificadorId = (verificadoPor != null)
                ? verificadoPor
                : (requestDto != null ? requestDto.verificadoPor() : null);
        return ResponseEntity.ok(remediacionService.verificarRemediacion(id, verificadorId));
    }
}
