package com.vulnfollowup.backend.controller;

//Controlador REST para el registro y carga segura de evidencias con trazabilidad SHA-256
import com.vulnfollowup.backend.dto.EvidenciaRequestDto;
import com.vulnfollowup.backend.dto.EvidenciaResponseDto;
import com.vulnfollowup.backend.servicio.EvidenciaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Controlador REST para la gestion de evidencias tecnicas (/api/v1/evidencias).
 *
 * Cumple estrictamente la arquitectura de Capas Cerradas:
 * - Delega todo calculo SHA-256, saneamiento y persistencia en 'EvidenciaService'.
 * - Recibe DTOs/Multipart y devuelve unicamente 'EvidenciaResponseDto'.
 */
@RestController
@RequestMapping("/api/v1/evidencias")
public class EvidenciaController {

    private final EvidenciaService evidenciaService;

    public EvidenciaController(EvidenciaService evidenciaService) {
        this.evidenciaService = evidenciaService;
    }

    /**
     * Lista todas las evidencias o filtra por hallazgo o remediación ({@code GET /api/v1/evidencias}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param hallazgoId identificador opcional del hallazgo para filtrar evidencias.
     * @param remediacionId identificador opcional de la remediación si no se especifica {@code hallazgoId}.
     * @return respuesta {@code 200 OK} con la lista de {@link EvidenciaResponseDto}.
     */
    @GetMapping
    public ResponseEntity<List<EvidenciaResponseDto>> listarEvidencias(
            @RequestParam(required = false) Long hallazgoId,
            @RequestParam(required = false) Long remediacionId) {
        if (hallazgoId != null) {
            return ResponseEntity.ok(evidenciaService.findByHallazgoId(hallazgoId));
        }
        if (remediacionId != null) {
            return ResponseEntity.ok(evidenciaService.findByRemediacionId(remediacionId));
        }
        return ResponseEntity.ok(evidenciaService.findAll());
    }

    /**
     * Consulta una evidencia específica por su identificador ({@code GET /api/v1/evidencias/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria de la evidencia solicitada.
     * @return respuesta {@code 200 OK} con la {@link EvidenciaResponseDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<EvidenciaResponseDto> obtenerEvidenciaPorId(@PathVariable Long id) {
        return evidenciaService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Lista todas las evidencias asociadas a un hallazgo ({@code GET /api/v1/evidencias/hallazgo/{hallazgoId}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param hallazgoId identificador del hallazgo consultado.
     * @return respuesta {@code 200 OK} con las evidencias del hallazgo.
     */
    @GetMapping("/hallazgo/{hallazgoId}")
    public ResponseEntity<List<EvidenciaResponseDto>> listarEvidenciasPorHallazgo(@PathVariable Long hallazgoId) {
        return ResponseEntity.ok(evidenciaService.findByHallazgoId(hallazgoId));
    }

    /**
     * Lista todas las evidencias vinculadas a una remediación ({@code GET /api/v1/evidencias/remediacion/{remediacionId}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param remediacionId identificador de la remediación consultada.
     * @return respuesta {@code 200 OK} con las evidencias asociadas a la remediación.
     */
    @GetMapping("/remediacion/{remediacionId}")
    public ResponseEntity<List<EvidenciaResponseDto>> listarEvidenciasPorRemediacion(
            @PathVariable Long remediacionId) {
        return ResponseEntity.ok(evidenciaService.findByRemediacionId(remediacionId));
    }

    /**
     * Registra los metadatos de una evidencia desde JSON calculando su huella SHA-256 ({@code POST /api/v1/evidencias}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}.
     * </p>
     *
     * @param requestDto metadatos validados de la evidencia a registrar.
     * @return respuesta {@code 201 Created} con la {@link EvidenciaResponseDto} almacenada.
     */
    @PostMapping
    public ResponseEntity<EvidenciaResponseDto> registrarEvidencia(
            @Valid @RequestBody EvidenciaRequestDto requestDto) {
        EvidenciaResponseDto creada = evidenciaService.registrarEvidencia(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Recibe y almacena un fichero real mediante {@code multipart/form-data} calculando su hash SHA-256 ({@code POST /api/v1/evidencias/upload}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}. El usuario autor se resuelve
     * de forma segura desde el contexto autenticado mediante {@code SecurityContextHelper}.
     * </p>
     *
     * @param archivo fichero adjunto recibido en la petición multipart.
     * @param hallazgoId identificador obligatorio del hallazgo vinculado.
     * @param remediacionId identificador opcional de la remediación asociada.
     * @param subidoPor identificador opcional de respaldo usado solo fuera de contexto HTTP autenticado.
     * @return respuesta {@code 201 Created} con los metadatos y SHA-256 de la evidencia almacenada.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EvidenciaResponseDto> subirEvidenciaMultipart(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam("hallazgoId") Long hallazgoId,
            @RequestParam(value = "remediacionId", required = false) Long remediacionId,
            @RequestParam(value = "subidoPor", required = false) Long subidoPor) {
        EvidenciaResponseDto creada = evidenciaService.subirEvidenciaMultipart(
                archivo, hallazgoId, remediacionId, subidoPor);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
}
