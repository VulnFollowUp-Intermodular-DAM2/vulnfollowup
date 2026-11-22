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

    //Endpoint GET /api/v1/hallazgos: devuelve el listado completo o filtrado por '?estado=...' (HTTP 200 OK)
    @GetMapping
    public ResponseEntity<List<HallazgoResponseDto>> listarHallazgos(
            @RequestParam(required = false) String estado) {
        if (estado != null && !estado.isBlank()) {
            return ResponseEntity.ok(hallazgoService.findByEstado(estado));
        }
        return ResponseEntity.ok(hallazgoService.findAll());
    }

    //Endpoint PATCH /api/v1/hallazgos/{id}/estado: transiciona el estado validando el flujo permitido
    @PatchMapping("/{id}/estado")
    public ResponseEntity<HallazgoResponseDto> actualizarEstado(
            @PathVariable Long id,
            @RequestParam(required = false) String estado,
            @RequestBody(required = false) HallazgoRequestDto body) {
        String estadoObjetivo = (estado != null && !estado.isBlank())
                ? estado
                : (body != null ? body.getEstado() : null);
        return ResponseEntity.ok(hallazgoService.actualizarEstado(id, estadoObjetivo));
    }

    //Endpoint GET /api/v1/hallazgos/{id}: consulta un hallazgo especifico por su ID (HTTP 200 OK o 404 Not Found)
    @GetMapping("/{id}")
    public ResponseEntity<HallazgoResponseDto> obtenerHallazgoPorId(@PathVariable Long id) {
        return hallazgoService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint GET /api/v1/hallazgos/activo/{activoId}: consulta los hallazgos de un activo concreto (HTTP 200 OK o 404 Not Found)
    @GetMapping("/activo/{activoId}")
    public ResponseEntity<List<HallazgoResponseDto>> listarHallazgosPorActivo(@PathVariable Long activoId) {
        return ResponseEntity.ok(hallazgoService.findByActivoId(activoId));
    }

    //Endpoint POST /api/v1/hallazgos: registra un nuevo hallazgo validando existencia de activo y vulnerabilidad (HTTP 201 Created)
    @PostMapping
    public ResponseEntity<HallazgoResponseDto> crearHallazgo(@RequestBody HallazgoRequestDto requestDto) {
        HallazgoResponseDto creado = hallazgoService.crearHallazgo(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}

