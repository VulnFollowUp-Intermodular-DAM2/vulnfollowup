package com.vulnfollowup.backend.controller;

//Controlador REST que expone el catalogo de activos protegidos de la organizacion
import com.vulnfollowup.backend.dto.ActivoDto;
import com.vulnfollowup.backend.servicio.ActivoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST que gestiona las peticiones sobre activos tecnologicos (/api/v1/activos).
 *
 * Cumplimiento estricto de la arquitectura de Capas Cerradas:
 * - El controlador no interactua directamente con la capa DAO / Repository.
 * - Toda la logica de negocio, filtrado y mapeo pasa por 'ActivoService'.
 * - La comunicacion se realiza exclusivamente mediante objetos 'ActivoDto'.
 */
@RestController
@RequestMapping("/api/v1/activos")
public class ActivoController {

    private final ActivoService activoService;

    //Inyeccion de dependencias por constructor del servicio de activos
    public ActivoController(ActivoService activoService) {
        this.activoService = activoService;
    }

    //Endpoint GET /api/v1/activos: devuelve el listado completo de activos o filtrado por parametro 'criticidad'
    @GetMapping
    public ResponseEntity<List<ActivoDto>> listarActivos(
            @RequestParam(required = false) String criticidad) {
        List<ActivoDto> activos;
        //Si se proporciona el parametro de consulta, delegamos en el servicio para filtrar; en caso contrario, listamos todos
        if (criticidad != null && !criticidad.isBlank()) {
            activos = activoService.findByCriticidad(criticidad.trim().toUpperCase());
        } else {
            activos = activoService.findAll();
        }
        return ResponseEntity.ok(activos);
    }

    //Endpoint GET /api/v1/activos/{id}: busca un activo por su clave primaria ID (devuelve 200 OK o 404 Not Found)
    @GetMapping("/{id}")
    public ResponseEntity<ActivoDto> obtenerActivoPorId(@PathVariable Long id) {
        return activoService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint POST /api/v1/activos: registra un nuevo activo tecnologico validando dominio y FKs (201 Created)
    @PostMapping
    public ResponseEntity<ActivoDto> crearActivo(@Valid @RequestBody ActivoDto dto) {
        ActivoDto creado = activoService.crearActivo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    //Endpoint PUT /api/v1/activos/{id}: actualiza un activo existente (200 OK, 404 Not Found o 409 Conflict)
    @PutMapping("/{id}")
    public ResponseEntity<ActivoDto> actualizarActivo(
            @PathVariable Long id,
            @Valid @RequestBody ActivoDto dto) {
        return ResponseEntity.ok(activoService.actualizarActivo(id, dto));
    }

    //Endpoint DELETE /api/v1/activos/{id}: desactivacion logica (activo = false, 204 No Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarActivo(@PathVariable Long id) {
        activoService.desactivarActivo(id);
        return ResponseEntity.noContent().build();
    }
}
