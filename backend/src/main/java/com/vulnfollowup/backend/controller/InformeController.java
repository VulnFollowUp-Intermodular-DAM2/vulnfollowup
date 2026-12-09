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
     * Encola una solicitud de informe en segundo plano y responde de inmediato con {@code 202 Accepted}
     * ({@code POST /api/v1/informes}).
     * <p>
     * Acceso autorizado para {@code ADMIN} y {@code ANALYST}.
     * </p>
     *
     * @param request parámetros opcionales del informe (título, formato {@code PDF} o {@code CSV} y rango de fechas).
     * @return respuesta {@code 202 Accepted} con el estado inicial {@link InformeEstadoDto} y su UUID asignado.
     */
    @PostMapping
    public ResponseEntity<InformeEstadoDto> solicitarInforme(
            @RequestBody(required = false) InformeRequestDto request) {
        InformeEstadoDto estado = informeService.solicitarInforme(request);
        return ResponseEntity.accepted().body(estado);
    }

    /**
     * Expone las métricas concurrentes de la cola acotada, el pool de workers y los contadores atómicos
     * ({@code GET /api/v1/informes/metricas}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @return respuesta {@code 200 OK} con la instantánea de métricas {@link InformeMetricasDto}.
     */
    @GetMapping("/metricas")
    public ResponseEntity<InformeMetricasDto> obtenerMetricas() {
        return ResponseEntity.ok(informeService.obtenerMetricas());
    }

    /**
     * Consulta el estado actual de un informe generado por su identificador UUID ({@code GET /api/v1/informes/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id identificador único UUID del informe solicitado.
     * @return respuesta {@code 200 OK} con {@link InformeEstadoDto} (o {@code 404 Not Found} si el UUID no existe).
     */
    @GetMapping("/{id}")
    public ResponseEntity<InformeEstadoDto> obtenerEstado(@PathVariable UUID id) {
        return ResponseEntity.ok(informeService.obtenerEstado(id));
    }

    /**
     * Canal Server-Sent Events (SSE) que emite el evento {@code informe-listo} cuando concluye la generación
     * ({@code GET /api/v1/informes/{id}/eventos}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id identificador único UUID del informe al que se suscribe el cliente.
     * @return instancia {@link SseEmitter} que notifica en tiempo real al completar la generación.
     */
    @GetMapping(value = "/{id}/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter suscribirEventos(@PathVariable UUID id) {
        return informeService.suscribirEventos(id);
    }

    /**
     * Descarga el contenido binario del informe generado (PDF o CSV) una vez completado
     * ({@code GET /api/v1/informes/{id}/descargar}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id identificador único UUID del informe listo para descargar.
     * @return respuesta {@code 200 OK} con las cabeceras {@code Content-Type}, {@code Content-Disposition} y los bytes del archivo.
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
