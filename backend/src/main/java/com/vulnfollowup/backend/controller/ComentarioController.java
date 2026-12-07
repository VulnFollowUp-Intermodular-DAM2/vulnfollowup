package com.vulnfollowup.backend.controller;

//Controlador REST para el historial de comentarios tecnicos en hallazgos
import com.vulnfollowup.backend.dto.ComentarioDto;
import com.vulnfollowup.backend.servicio.ComentarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para la gestion de comentarios de hallazgos (/api/v1/comentarios).
 *
 * Cumple estrictamente la arquitectura de Capas Cerradas:
 * - Se comunica unicamente con 'ComentarioService' mediante 'ComentarioDto'.
 */
@RestController
@RequestMapping("/api/v1/comentarios")
public class ComentarioController {

    private final ComentarioService comentarioService;

    public ComentarioController(ComentarioService comentarioService) {
        this.comentarioService = comentarioService;
    }

    /**
     * Lista todos los comentarios registrados o filtra opcionalmente por hallazgo ({@code GET /api/v1/comentarios}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param hallazgoId identificador opcional del hallazgo para filtrar sus notas cronológicamente.
     * @return respuesta {@code 200 OK} con la lista de {@link ComentarioDto} enriquecidos.
     */
    @GetMapping
    public ResponseEntity<List<ComentarioDto>> listarComentarios(
            @RequestParam(required = false) Long hallazgoId) {
        if (hallazgoId != null) {
            return ResponseEntity.ok(comentarioService.findByHallazgoId(hallazgoId));
        }
        return ResponseEntity.ok(comentarioService.findAll());
    }

    /**
     * Consulta un comentario concreto por su identificador ({@code GET /api/v1/comentarios/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria del comentario solicitado.
     * @return respuesta {@code 200 OK} con el {@link ComentarioDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ComentarioDto> obtenerComentarioPorId(@PathVariable Long id) {
        return comentarioService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Devuelve el historial cronológico de comentarios de un hallazgo ({@code GET /api/v1/comentarios/hallazgo/{hallazgoId}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param hallazgoId identificador del hallazgo cuyos comentarios se desean consultar.
     * @return respuesta {@code 200 OK} con los comentarios ordenados cronológicamente.
     */
    @GetMapping("/hallazgo/{hallazgoId}")
    public ResponseEntity<List<ComentarioDto>> listarComentariosPorHallazgo(@PathVariable Long hallazgoId) {
        return ResponseEntity.ok(comentarioService.findByHallazgoId(hallazgoId));
    }

    /**
     * Registra una nueva nota técnica sobre un hallazgo ({@code POST /api/v1/comentarios}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}. El autor se resuelve desde el contexto
     * autenticado mediante {@code SecurityContextHelper}.
     * </p>
     *
     * @param dto datos validados del comentario a registrar.
     * @return respuesta {@code 201 Created} con el {@link ComentarioDto} creado.
     */
    @PostMapping
    public ResponseEntity<ComentarioDto> crearComentario(@Valid @RequestBody ComentarioDto dto) {
        ComentarioDto creado = comentarioService.crearComentario(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}
