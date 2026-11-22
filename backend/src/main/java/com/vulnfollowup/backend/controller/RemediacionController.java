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

    //Endpoint GET /api/v1/remediaciones: lista todas las remediaciones o filtra opcionalmente por '?hallazgoId='
    @GetMapping
    public ResponseEntity<List<RemediacionResponseDto>> listarRemediaciones(
            @RequestParam(required = false) Long hallazgoId) {
        if (hallazgoId != null) {
            return ResponseEntity.ok(remediacionService.findByHallazgoId(hallazgoId));
        }
        return ResponseEntity.ok(remediacionService.findAll());
    }

    //Endpoint GET /api/v1/remediaciones/{id}: consulta una remediacion por su ID (200 OK o 404 Not Found)
    @GetMapping("/{id}")
    public ResponseEntity<RemediacionResponseDto> obtenerRemediacionPorId(@PathVariable Long id) {
        return remediacionService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint GET /api/v1/remediaciones/hallazgo/{hallazgoId}: consulta los planes de un hallazgo concreto
    @GetMapping("/hallazgo/{hallazgoId}")
    public ResponseEntity<List<RemediacionResponseDto>> listarRemediacionesPorHallazgo(
            @PathVariable Long hallazgoId) {
        return ResponseEntity.ok(remediacionService.findByHallazgoId(hallazgoId));
    }

    //Endpoint POST /api/v1/remediaciones: crea un plan de accion y mueve el hallazgo a EN_REMEDIACION (201 Created)
    @PostMapping
    public ResponseEntity<RemediacionResponseDto> crearRemediacion(
            @Valid @RequestBody RemediacionRequestDto requestDto) {
        RemediacionResponseDto creada = remediacionService.crearRemediacion(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    //Endpoint PATCH /api/v1/remediaciones/{id}/verificar: doble verificacion cruzada y cierre del hallazgo a RESUELTO
    @PatchMapping("/{id}/verificar")
    public ResponseEntity<RemediacionResponseDto> verificarRemediacion(
            @PathVariable Long id,
            @RequestParam(required = false) Long verificadoPor,
            @RequestBody(required = false) RemediacionRequestDto requestDto) {
        Long verificadorId = (verificadoPor != null)
                ? verificadoPor
                : (requestDto != null ? requestDto.getVerificadoPor() : null);
        return ResponseEntity.ok(remediacionService.verificarRemediacion(id, verificadorId));
    }
}
