package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.dto.ImportacionLoteResponseDto;
import com.vulnfollowup.backend.servicio.ImportacionLoteService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Controlador REST para la importación masiva de lotes JSON y consulta de historial.
 * - POST /api/v1/importaciones/vulnerabilidades -> 202 Accepted (procesamiento en segundo plano)
 * - GET  /api/v1/importaciones                  -> 200 OK (historial de lotes)
 * - GET  /api/v1/importaciones/{id}             -> 200 OK o 404 Not Found
 */
@RestController
@RequestMapping("/api/v1/importaciones")
public class ImportacionController {

    private final ImportacionLoteService importacionLoteService;

    public ImportacionController(ImportacionLoteService importacionLoteService) {
        this.importacionLoteService = importacionLoteService;
    }

    /**
     * Inicia de forma asíncrona una importación masiva de vulnerabilidades desde un fichero JSON
     * ({@code POST /api/v1/importaciones/vulnerabilidades}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}. El identificador real de ejecución se resuelve
     * mediante {@code SecurityContextHelper} ignorando manipulaciones del cliente.
     * </p>
     *
     * @param file fichero JSON multipart que contiene el arreglo de vulnerabilidades a importar.
     * @param ejecutadoPor identificador opcional de respaldo usado únicamente fuera de contexto HTTP autenticado.
     * @return respuesta {@code 202 Accepted} con el estado inicial del lote {@link ImportacionLoteResponseDto}.
     */
    @PostMapping(value = "/vulnerabilidades", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportacionLoteResponseDto> importarVulnerabilidades(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "ejecutadoPor", required = false) Long ejecutadoPor
    ) {
        var loteIniciado = importacionLoteService.iniciarImportacionVulnerabilidades(file, ejecutadoPor);
        return ResponseEntity.accepted().body(loteIniciado);
    }

    /**
     * Lista el historial de todos los lotes de importación ejecutados ({@code GET /api/v1/importaciones}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @return respuesta {@code 200 OK} con el listado ordenado de {@link ImportacionLoteResponseDto}.
     */
    @GetMapping
    public ResponseEntity<List<ImportacionLoteResponseDto>> listarLotes() {
        return ResponseEntity.ok(importacionLoteService.listarTodos());
    }

    /**
     * Consulta el detalle y estado de un lote de importación por su identificador ({@code GET /api/v1/importaciones/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria del lote de importación.
     * @return respuesta {@code 200 OK} con {@link ImportacionLoteResponseDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ImportacionLoteResponseDto> obtenerPorId(@PathVariable Long id) {
        return importacionLoteService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
