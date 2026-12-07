package com.vulnfollowup.backend.controller;

//Controlador REST para verificar el estado de salud y conectividad de la API
import com.vulnfollowup.backend.dto.HealthResponseDto;
import com.vulnfollowup.backend.servicio.HealthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;



/**
 * Controlador REST que expone el endpoint de comprobación de salud del sistema ({@code /api/v1/health}).
 *
 * Cumple la arquitectura de Capas Cerradas: delega la verificación en {@link HealthService}
 * y devuelve únicamente {@link HealthResponseDto} ({@code 200 OK} si {@code UP}, {@code 503 Service Unavailable}
 * si {@code DEGRADED}) sin exponer detalles técnicos internos en caso de error.
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {this.healthService = healthService;}


    /**
     * Verifica la disponibilidad del servicio y la conexión física contra PostgreSQL.
     *
     * @return {@code 200 OK} si el pool responde correctamente o {@code 503 Service Unavailable} si está degradado.
     */
    @GetMapping("/health")
    public ResponseEntity<HealthResponseDto> checkHealth() {
        var health = healthService.checkHealth();

        return health.isUp()
            ? ResponseEntity.ok(health)
            : ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(health);

    }
}
