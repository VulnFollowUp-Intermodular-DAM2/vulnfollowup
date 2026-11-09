package com.vulnfollowup.backend.controller;

import com.vulnfollowup.backend.conexion.DatabaseConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> checkHealth() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("service", "VulnFollowUp Backend API");
        response.put("timestamp", OffsetDateTime.now(ZoneOffset.UTC).toString());

        try (Connection conn = DatabaseConnection.getConnection()) {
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
            log.error("Fallo de salud al comprobar conexión con PostgreSQL: {}", e.getMessage());
            response.put("status", "DEGRADED");
            response.put("database", "DISCONNECTED");
            response.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
        }
    }
}
