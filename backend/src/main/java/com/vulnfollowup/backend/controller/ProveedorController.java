package com.vulnfollowup.backend.controller;

//Controlador REST que expone los proveedores TIC y su clasificacion de riesgo
import com.vulnfollowup.backend.dao.ProveedorDao;
import com.vulnfollowup.backend.modelo.Proveedor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST que gestiona las consultas sobre proveedores TIC (/api/v1/proveedores).
 *
 * Mapea las entidades de PostgreSQL requeridas para la clasificacion DORA / SGE
 * mediante el patron DAO y conexion JDBC pura.
 */
@RestController
@RequestMapping("/api/v1/proveedores")
public class ProveedorController {

    private final ProveedorDao proveedorDao;

    //Inyeccion de dependencias por constructor del DAO de proveedores
    public ProveedorController(ProveedorDao proveedorDao) {
        this.proveedorDao = proveedorDao;
    }

    //Endpoint GET /api/v1/proveedores: devuelve la coleccion completa de proveedores TIC registrados
    @GetMapping
    public ResponseEntity<List<Proveedor>> listarProveedores() {
        return ResponseEntity.ok(proveedorDao.findAll());
    }

    //Endpoint GET /api/v1/proveedores/{id}: busca un proveedor por su ID (devuelve 200 OK o 404 Not Found)
    @GetMapping("/{id}")
    public ResponseEntity<Proveedor> obtenerProveedorPorId(@PathVariable Integer id) {
        return proveedorDao.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
