package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.dto.InformeEstadoDto;
import com.vulnfollowup.backend.dto.InformeMetricasDto;
import com.vulnfollowup.backend.dto.InformeRequestDto;
import com.vulnfollowup.backend.servicio.InformeService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

/**
 * Controlador REST para la generación concurrente de informes ejecutivos (PDF/CSV),
 * consulta de métricas en tiempo real, suscripción SSE y descarga del archivo resultante.
 */
@RestController
@RequestMapping("/api/v1/informes")
public class InformeController {

    private final InformeService informeService;

    public InformeController(InformeService informeService) {
        this.informeService = informeService;
    }

    /**
     * Encola una solicitud de informe en segundo plano y responde de inmediato con {@code 202 Accepted}.
     */
    @PostMapping
    public ResponseEntity<InformeEstadoDto> solicitarInforme(
            @RequestBody(required = false) InformeRequestDto request) {
        InformeEstadoDto estado = informeService.solicitarInforme(request);
        return ResponseEntity.accepted().body(estado);
    }

    /**
     * Expone las métricas concurrentes de la cola acotada, el pool de workers y los contadores atómicos.
     */
    @GetMapping("/metricas")
    public ResponseEntity<InformeMetricasDto> obtenerMetricas() {
        return ResponseEntity.ok(informeService.obtenerMetricas());
    }

    /**
     * Consulta el estado actual de un informe generado por su identificador UUID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<InformeEstadoDto> obtenerEstado(@PathVariable UUID id) {
        return ResponseEntity.ok(informeService.obtenerEstado(id));
    }

    /**
     * Canal Server-Sent Events (SSE) que emite el evento {@code informe-listo} cuando concluye la generación.
     */
    @GetMapping(value = "/{id}/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter suscribirEventos(@PathVariable UUID id) {
        return informeService.suscribirEventos(id);
    }

    /**
     * Descarga el contenido binario del informe generado (PDF o CSV) una vez completado.
     */
    @GetMapping("/{id}/descargar")
    public ResponseEntity<byte[]> descargarInforme(@PathVariable UUID id) {
        InformeService.ArchivoDescarga archivo = informeService.obtenerArchivoParaDescarga(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(archivo.mediaType());
        headers.setContentLength(archivo.contenido().length);
        headers.setContentDisposition(ContentDisposition.attachment().filename(archivo.nombreArchivo()).build());
        return ResponseEntity.ok()
                .headers(headers)
                .body(archivo.contenido());
    }
}
