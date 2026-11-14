package com.vulnfollowup.backend.controller;

//Controlador REST que expone los proveedores TIC y su clasificacion de riesgo
import com.vulnfollowup.backend.dto.ProveedorDto;
import com.vulnfollowup.backend.servicio.ProveedorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
}
