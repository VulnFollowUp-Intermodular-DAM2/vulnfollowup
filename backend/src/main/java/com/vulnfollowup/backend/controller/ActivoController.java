package com.vulnfollowup.backend.controller;

//Controlador REST que expone el catalogo de activos protegidos de la organizacion
import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.modelo.Activo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST que gestiona las peticiones sobre activos tecnologicos (/api/v1/activos).
 *
 * Utiliza el patron DAO con JDBC puro (a traves de ActivoDao) para interactuar directamente
 * con la tabla 'activos' de PostgreSQL sin depender de JPA.
 */
@RestController
@RequestMapping("/api/v1/activos")
public class ActivoController {

    private final ActivoDao activoDao;

    //Inyeccion de dependencias por constructor recomendada en Spring Boot para facilitar pruebas unitarias
    public ActivoController(ActivoDao activoDao) {
        this.activoDao = activoDao;
    }

    //Endpoint GET /api/v1/activos: devuelve el listado completo o filtrado por parametro 'criticidad'
    @GetMapping
    public ResponseEntity<List<Activo>> listarActivos(
            @RequestParam(required = false) String criticidad) {
        List<Activo> activos;
        //Si se proporciona el parametro de consulta, filtramos en BBDD; en caso contrario, devolvemos todos
        if (criticidad != null && !criticidad.isBlank()) {
            activos = activoDao.findByCriticidad(criticidad.toUpperCase());
        } else {
            activos = activoDao.findAll();
        }
        return ResponseEntity.ok(activos);
    }

    //Endpoint GET /api/v1/activos/{id}: busca un activo por su clave primaria ID (devuelve 200 OK o 404 Not Found)
    @GetMapping("/{id}")
    public ResponseEntity<Activo> obtenerActivoPorId(@PathVariable Long id) {
        return activoDao.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
