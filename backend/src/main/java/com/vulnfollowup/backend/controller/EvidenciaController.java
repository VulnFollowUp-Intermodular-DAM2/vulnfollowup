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

    //Endpoint GET /api/v1/evidencias: lista evidencias con filtros opcionales '?hallazgoId=' o '?remediacionId='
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

    //Endpoint GET /api/v1/evidencias/{id}: consulta una evidencia especifica por ID
    @GetMapping("/{id}")
    public ResponseEntity<EvidenciaResponseDto> obtenerEvidenciaPorId(@PathVariable Long id) {
        return evidenciaService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint GET /api/v1/evidencias/hallazgo/{hallazgoId}: lista las evidencias de un hallazgo
    @GetMapping("/hallazgo/{hallazgoId}")
    public ResponseEntity<List<EvidenciaResponseDto>> listarEvidenciasPorHallazgo(@PathVariable Long hallazgoId) {
        return ResponseEntity.ok(evidenciaService.findByHallazgoId(hallazgoId));
    }

    //Endpoint GET /api/v1/evidencias/remediacion/{remediacionId}: lista las evidencias de una remediacion
    @GetMapping("/remediacion/{remediacionId}")
    public ResponseEntity<List<EvidenciaResponseDto>> listarEvidenciasPorRemediacion(
            @PathVariable Long remediacionId) {
        return ResponseEntity.ok(evidenciaService.findByRemediacionId(remediacionId));
    }

    //Endpoint POST /api/v1/evidencias: registra evidencia via JSON calculando SHA-256 en backend (201 Created)
    @PostMapping
    public ResponseEntity<EvidenciaResponseDto> registrarEvidencia(
            @Valid @RequestBody EvidenciaRequestDto requestDto) {
        EvidenciaResponseDto creada = evidenciaService.registrarEvidencia(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    //Endpoint POST /api/v1/evidencias/upload: sube un fichero fisico real via multipart/form-data (201 Created)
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
