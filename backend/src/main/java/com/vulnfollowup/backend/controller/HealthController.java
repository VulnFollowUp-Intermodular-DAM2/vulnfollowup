package com.vulnfollowup.backend.controller;

//Controlador REST para verificar el estado de salud y conectividad de la API
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controlador REST que expone el endpoint de comprobacion de salud del sistema (/api/v1/health).
 *
 * Funcionalidad:
 * - Valida que el servidor de Spring Boot responde correctamente a peticiones HTTP.
 * - Comprueba una conexion fisica y activa contra PostgreSQL a traves del bean DataSource
 *   respaldado por HikariCP utilizando el metodo 'isValid(timeout)'.
 * - Devuelve un JSON estructurado con status UP (HTTP 200) o DEGRADED (HTTP 503) si la base de datos falla.
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Endpoint GET /api/v1/health: verifica respuesta de la API y conexion real con la BBDD
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> checkHealth() {
        //Utilizamos LinkedHashMap para conservar un orden predecible en las claves del JSON resultante
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("service", "VulnFollowUp Backend API");
        response.put("timestamp", OffsetDateTime.now(ZoneOffset.UTC).toString());

        //Intentamos obtener una conexion del pool y verificar su validez con timeout de 2 segundos
        try (Connection conn = dataSource.getConnection()) {
            if (conn != null && conn.isValid(2)) {
                response.put("status", "UP");
                response.put("database", "CONNECTED");
                response.put("databaseCatalog", conn.getCatalog());
                return ResponseEntity.ok(response);
            } else {
                response.put("status", "DEGRADED");
                response.put("database", "DISCONNECTED");
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
            }
        } catch (Exception e) {
            log.error("Fallo de salud al comprobar conexion con PostgreSQL: {}", e.getMessage());
            response.put("status", "DEGRADED");
            response.put("database", "DISCONNECTED");
            response.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
        }
    }
}
