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

    //Endpoint GET /api/v1/proveedores: devuelve la coleccion completa de proveedores TIC registrados
    @GetMapping
    public ResponseEntity<List<ProveedorDto>> listarProveedores() {
        return ResponseEntity.ok(proveedorService.findAll());
    }

    //Endpoint GET /api/v1/proveedores/{id}: busca un proveedor por su ID (devuelve 200 OK o 404 Not Found)
    @GetMapping("/{id}")
    public ResponseEntity<ProveedorDto> obtenerProveedorPorId(@PathVariable Integer id) {
        return proveedorService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint POST /api/v1/proveedores: registra un nuevo proveedor TIC validando unicidad de nombre/CIF (201 Created)
    @PostMapping
    public ResponseEntity<ProveedorDto> crearProveedor(@Valid @RequestBody ProveedorDto dto) {
        ProveedorDto creado = proveedorService.crearProveedor(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    //Endpoint PUT /api/v1/proveedores/{id}: actualiza un proveedor TIC existente (200 OK, 404 o 409)
    @PutMapping("/{id}")
    public ResponseEntity<ProveedorDto> actualizarProveedor(
            @PathVariable Integer id,
            @Valid @RequestBody ProveedorDto dto) {
        return ResponseEntity.ok(proveedorService.actualizarProveedor(id, dto));
    }

    //Endpoint DELETE /api/v1/proveedores/{id}: desactivacion logica (activo = false, 204 No Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarProveedor(@PathVariable Integer id) {
        proveedorService.desactivarProveedor(id);
        return ResponseEntity.noContent().build();
    }
}
