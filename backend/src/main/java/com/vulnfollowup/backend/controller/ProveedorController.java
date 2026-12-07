package com.vulnfollowup.backend.controller;

//Controlador REST que expone los proveedores TIC y su clasificacion de riesgo
import com.vulnfollowup.backend.dto.ProveedorDto;
import com.vulnfollowup.backend.servicio.ProveedorService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST que gestiona las consultas sobre proveedores TIC (/api/v1/proveedores).
 *
 * Cumplimiento estricto de la arquitectura de Capas Cerradas:
 * - El controlador delega toda la recuperacion y transformacion en 'ProveedorService'.
 * - Devuelve unicamente objetos 'ProveedorDto' a los clientes de la API REST.
 */
@RestController
@RequestMapping("/api/v1/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    //Inyeccion de dependencias por constructor del servicio de proveedores
    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    /**
     * Lista la colección completa de proveedores TIC registrados ({@code GET /api/v1/proveedores}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @return respuesta {@code 200 OK} con el listado de {@link ProveedorDto}.
     */
    @GetMapping
    public ResponseEntity<List<ProveedorDto>> listarProveedores() {
        return ResponseEntity.ok(proveedorService.findAll());
    }

    /**
     * Busca un proveedor TIC concreto por su identificador único ({@code GET /api/v1/proveedores/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria del proveedor solicitado.
     * @return respuesta {@code 200 OK} con el {@link ProveedorDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ProveedorDto> obtenerProveedorPorId(@PathVariable Integer id) {
        return proveedorService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Registra un nuevo proveedor TIC validando la unicidad de nombre y CIF/NIF ({@code POST /api/v1/proveedores}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param dto datos validados del nuevo proveedor TIC.
     * @return respuesta {@code 201 Created} con el {@link ProveedorDto} persistido.
     */
    @PostMapping
    public ResponseEntity<ProveedorDto> crearProveedor(@Valid @RequestBody ProveedorDto dto) {
        ProveedorDto creado = proveedorService.crearProveedor(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Actualiza un proveedor TIC existente ({@code PUT /api/v1/proveedores/{id}}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param id clave primaria del proveedor a modificar.
     * @param dto nuevos valores validados del proveedor TIC.
     * @return respuesta {@code 200 OK} con el {@link ProveedorDto} actualizado; responde {@code 404} o {@code 409} ante error.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ProveedorDto> actualizarProveedor(
            @PathVariable Integer id,
            @Valid @RequestBody ProveedorDto dto) {
        return ResponseEntity.ok(proveedorService.actualizarProveedor(id, dto));
    }

    /**
     * Desactiva lógicamente un proveedor TIC estableciendo {@code activo = false} ({@code DELETE /api/v1/proveedores/{id}}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param id clave primaria del proveedor a desactivar.
     * @return respuesta {@code 204 No Content} si la baja lógica se completa.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarProveedor(@PathVariable Integer id) {
        proveedorService.desactivarProveedor(id);
        return ResponseEntity.noContent().build();
    }
}
