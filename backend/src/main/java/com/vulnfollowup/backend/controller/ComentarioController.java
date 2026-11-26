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

    //Endpoint GET /api/v1/comentarios: lista todos los comentarios o filtra por '?hallazgoId='
    @GetMapping
    public ResponseEntity<List<ComentarioDto>> listarComentarios(
            @RequestParam(required = false) Long hallazgoId) {
        if (hallazgoId != null) {
            return ResponseEntity.ok(comentarioService.findByHallazgoId(hallazgoId));
        }
        return ResponseEntity.ok(comentarioService.findAll());
    }

    //Endpoint GET /api/v1/comentarios/{id}: consulta un comentario concreto por su ID
    @GetMapping("/{id}")
    public ResponseEntity<ComentarioDto> obtenerComentarioPorId(@PathVariable Long id) {
        return comentarioService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint GET /api/v1/comentarios/hallazgo/{hallazgoId}: historial cronologico de notas del hallazgo
    @GetMapping("/hallazgo/{hallazgoId}")
    public ResponseEntity<List<ComentarioDto>> listarComentariosPorHallazgo(@PathVariable Long hallazgoId) {
        return ResponseEntity.ok(comentarioService.findByHallazgoId(hallazgoId));
    }

    //Endpoint POST /api/v1/comentarios: registra una nueva nota tecnica en un hallazgo (201 Created)
    @PostMapping
    public ResponseEntity<ComentarioDto> crearComentario(@Valid @RequestBody ComentarioDto dto) {
        ComentarioDto creado = comentarioService.crearComentario(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}
