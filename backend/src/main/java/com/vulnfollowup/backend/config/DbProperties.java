package com.vulnfollowup.backend.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades tipadas y validadas de conexión a PostgreSQL (prefijo 'app.db').
 *
 * - Fail-fast: Spring Boot valida todas las restricciones al arrancar la aplicación.
 * - Seguridad: sobrescribe toString() para enmascarar la contraseña y evitar fugas en logs.
 */
@Validated
@ConfigurationProperties(prefix = "app.db")
public record DbProperties(
        @NotBlank String host,
        @Min(1) @Max(65535) int port,
        @NotBlank String name,
        @NotBlank String user,
        @NotBlank String password,
        @DefaultValue("10") @Min(1) int maxPoolSize,
        @DefaultValue("30000") long connectionTimeoutMs
) {

    public String jdbcUrl() {
        return "jdbc:postgresql://%s:%d/%s".formatted(host, port, name);
    }

    @Override
    public String toString() {
        return "DbProperties[host=%s, port=%d, name=%s, user=%s, password=****, maxPoolSize=%d, connectionTimeoutMs=%d]"
                .formatted(host, port, name, user, maxPoolSize, connectionTimeoutMs);
    }
}
