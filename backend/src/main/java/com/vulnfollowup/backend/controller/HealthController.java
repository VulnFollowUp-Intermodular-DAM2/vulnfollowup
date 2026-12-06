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
 * Controlador REST que expone el endpoint de comprobación de salud del sistema (/api/v1/health).
 *
 * Cumple la arquitectura de Capas Cerradas: delega la verificación en HealthService
 * y devuelve únicamente HealthResponseDto (200 OK si UP, 503 Service Unavailable si DEGRADED)
 * sin exponer detalles técnicos internos en caso de error.
 */


@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {this.healthService = healthService;}


    //Endpoint GET /api/v1/health: verifica a través del servicio que responde o no la BBDD, con un operador ternario y consultando
    //el metodo boolean en el healthResponseDto  isUp es true o false (dto que devuelve el servicio).

    @GetMapping("/health")
    public ResponseEntity<HealthResponseDto> checkHealth() {
        var health = healthService.checkHealth();

        return health.isUp()
            ? ResponseEntity.ok(health)
            : ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(health);

    }
}
