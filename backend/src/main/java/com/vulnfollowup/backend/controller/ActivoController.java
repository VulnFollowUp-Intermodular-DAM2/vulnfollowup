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

    /**
     * Lista todos los activos registrados o filtra por su nivel de criticidad ({@code GET /api/v1/activos}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param criticidad nivel de criticidad opcional para filtrar los activos; si es nulo o vacío lista todos.
     * @return respuesta {@code 200 OK} con la lista de {@link ActivoDto} encontrada.
     */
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

    /**
     * Obtiene un activo tecnológico por su identificador único ({@code GET /api/v1/activos/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria del activo solicitado.
     * @return respuesta {@code 200 OK} con el {@link ActivoDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ActivoDto> obtenerActivoPorId(@PathVariable Long id) {
        return activoService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Registra un nuevo activo tecnológico validando dominio y claves foráneas ({@code POST /api/v1/activos}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param dto datos validados del nuevo activo.
     * @return respuesta {@code 201 Created} con el {@link ActivoDto} persistido.
     */
    @PostMapping
    public ResponseEntity<ActivoDto> crearActivo(@Valid @RequestBody ActivoDto dto) {
        ActivoDto creado = activoService.crearActivo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Actualiza un activo tecnológico existente ({@code PUT /api/v1/activos/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}.
     * </p>
     *
     * @param id clave primaria del activo a modificar.
     * @param dto nuevos valores validados para el activo.
     * @return respuesta {@code 200 OK} con el {@link ActivoDto} actualizado; responde {@code 404} o {@code 409} en caso de error.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ActivoDto> actualizarActivo(
            @PathVariable Long id,
            @Valid @RequestBody ActivoDto dto) {
        return ResponseEntity.ok(activoService.actualizarActivo(id, dto));
    }

    /**
     * Desactiva lógicamente un activo estableciendo {@code activo = false} ({@code DELETE /api/v1/activos/{id}}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param id clave primaria del activo a desactivar.
     * @return respuesta {@code 204 No Content} si la desactivación se completa.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarActivo(@PathVariable Long id) {
        activoService.desactivarActivo(id);
        return ResponseEntity.noContent().build();
    }
}
