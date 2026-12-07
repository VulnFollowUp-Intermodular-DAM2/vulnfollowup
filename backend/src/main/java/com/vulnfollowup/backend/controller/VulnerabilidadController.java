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

    /**
     * Lista todas las vulnerabilidades registradas en el catálogo ({@code GET /api/v1/vulnerabilidades}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @return respuesta {@code 200 OK} con el listado de {@link VulnerabilidadDto}.
     */
    @GetMapping
    public ResponseEntity<List<VulnerabilidadDto>> listarVulnerabilidades() {
        return ResponseEntity.ok(vulnerabilidadService.findAll());
    }

    /**
     * Consulta una vulnerabilidad específica por su identificador único ({@code GET /api/v1/vulnerabilidades/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria de la vulnerabilidad solicitada.
     * @return respuesta {@code 200 OK} con el {@link VulnerabilidadDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<VulnerabilidadDto> obtenerVulnerabilidadPorId(@PathVariable Long id) {
        return vulnerabilidadService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Registra una nueva vulnerabilidad en el catálogo validando unicidad de CVE y rango CVSS
     * ({@code POST /api/v1/vulnerabilidades}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param dto datos de la vulnerabilidad a registrar.
     * @return respuesta {@code 201 Created} con el {@link VulnerabilidadDto} persistido.
     */
    @PostMapping
    public ResponseEntity<VulnerabilidadDto> crearVulnerabilidad(@RequestBody VulnerabilidadDto dto) {
        VulnerabilidadDto creada = vulnerabilidadService.crearVulnerabilidad(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
}

