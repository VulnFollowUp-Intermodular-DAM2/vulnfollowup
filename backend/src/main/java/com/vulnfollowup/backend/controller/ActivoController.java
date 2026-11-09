package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.modelo.Activo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/activos")
public class ActivoController {

    private final ActivoDao activoDao;

    public ActivoController(ActivoDao activoDao) {
        this.activoDao = activoDao;
    }

    @GetMapping
    public ResponseEntity<List<Activo>> listarActivos(
            @RequestParam(required = false) String criticidad) {
        List<Activo> activos;
        if (criticidad != null && !criticidad.isBlank()) {
            activos = activoDao.findByCriticidad(criticidad.toUpperCase());
        } else {
            activos = activoDao.findAll();
        }
        return ResponseEntity.ok(activos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Activo> obtenerActivoPorId(@PathVariable Long id) {
        return activoDao.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
