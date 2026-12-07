package com.vulnfollowup.backend.dto;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;


/**
 * DTO inmutable de salida para el endpoint de comprobación de salud ({@code GET /api/v1/health}).
 * Omite los campos nulos al serializar JSON para evitar exponer detalles internos en estado {@code DEGRADED}.
 *
 * @param service nombre descriptivo del servicio backend.
 * @param timestamp marca temporal UTC de la comprobación.
 * @param status estado general del servicio ({@code UP} o {@code DEGRADED}).
 * @param database estado de la conectividad con PostgreSQL ({@code CONNECTED} o {@code DISCONNECTED}).
 * @param databaseCatalog nombre del catálogo conectado cuando la base de datos está disponible.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HealthResponseDto(
        String service,
        String timestamp,
        String status,
        String database,
        String databaseCatalog
) {
    private static final String SERVICE_NAME = "VulnFollowUp Backend API";

    /**
     * Construye una respuesta saludable ({@code UP}) con el catálogo activo de PostgreSQL.
     *
     * @param databaseCatalog nombre de la base de datos activa reportada por JDBC.
     * @return instancia {@link HealthResponseDto} en estado {@code UP}.
     */
    public static HealthResponseDto up(String databaseCatalog) {
        return new HealthResponseDto(
                SERVICE_NAME,
                OffsetDateTime.now(ZoneOffset.UTC).toString(),
                "UP",
                "CONNECTED",
                databaseCatalog
        );
    }

    /**
     * Construye una respuesta degradada ({@code DEGRADED}) sin detalles técnicos internos.
     *
     * @return instancia {@link HealthResponseDto} con base de datos desconectada.
     */
    public static HealthResponseDto degraded() {
        return new HealthResponseDto(
                SERVICE_NAME,
                OffsetDateTime.now(ZoneOffset.UTC).toString(),
                "DEGRADED",
                "DISCONNECTED",
                null
        );
    }

    /**
     * Indica si el estado de salud es operativo ({@code UP}) para decidir el código HTTP en el controlador.
     * Se marca con {@code @JsonIgnore} para evitar que Jackson lo interprete como una propiedad JSON adicional.
     *
     * @return {@code true} cuando {@code status} equivale a {@code "UP"}.
     */
    @JsonIgnore
    public boolean isUp() {
        return "UP".equals(status);
    }
}
