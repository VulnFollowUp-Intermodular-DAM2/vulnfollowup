package com.vulnfollowup.backend.controller;

//Controlador REST que expone el catalogo de vulnerabilidades y gestiona nuevos registros
import com.vulnfollowup.backend.dto.VulnerabilidadDto;
import com.vulnfollowup.backend.servicio.VulnerabilidadService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST para el catalogo de vulnerabilidades de seguridad (/api/v1/vulnerabilidades).
 *
 * Sigue la regla de Capas Cerradas:
 * - Se comunica exclusivamente con 'VulnerabilidadService'.
 * - Recibe y emite unicamente objetos 'VulnerabilidadDto'.
 */
@RestController
@RequestMapping("/api/v1/vulnerabilidades")
public class VulnerabilidadController {

    private final VulnerabilidadService vulnerabilidadService;

    //Inyeccion de dependencias por constructor del servicio de vulnerabilidades
    public VulnerabilidadController(VulnerabilidadService vulnerabilidadService) {
        this.vulnerabilidadService = vulnerabilidadService;
    }

    //Endpoint GET /api/v1/vulnerabilidades: lista todas las vulnerabilidades registradas (HTTP 200 OK)
    @GetMapping
    public ResponseEntity<List<VulnerabilidadDto>> listarVulnerabilidades() {
        return ResponseEntity.ok(vulnerabilidadService.findAll());
    }

    //Endpoint GET /api/v1/vulnerabilidades/{id}: consulta una vulnerabilidad por ID (HTTP 200 OK o 404 Not Found)
    @GetMapping("/{id}")
    public ResponseEntity<VulnerabilidadDto> obtenerVulnerabilidadPorId(@PathVariable Long id) {
        return vulnerabilidadService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint POST /api/v1/vulnerabilidades: registra una nueva vulnerabilidad validando CVSS y CVE (HTTP 201 Created)
    @PostMapping
    public ResponseEntity<VulnerabilidadDto> crearVulnerabilidad(@RequestBody VulnerabilidadDto dto) {
        VulnerabilidadDto creada = vulnerabilidadService.crearVulnerabilidad(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
}

