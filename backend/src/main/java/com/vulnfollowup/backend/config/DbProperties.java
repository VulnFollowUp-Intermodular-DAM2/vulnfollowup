package com.vulnfollowup.backend.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades tipadas y validadas de conexión a PostgreSQL (prefijo {@code app.db}).
 * <p>
 * Spring Boot valida todas las restricciones al arrancar la aplicación (fail-fast) y
 * sobrescribe {@link #toString()} para enmascarar la contraseña y evitar fugas en logs.
 * </p>
 *
 * @param host nombre de host o dirección IP del servidor PostgreSQL.
 * @param port puerto TCP de escucha de PostgreSQL.
 * @param name nombre de la base de datos de destino.
 * @param user usuario JDBC utilizado para autenticar el pool.
 * @param password contraseña del usuario JDBC cargada desde configuración externa o secretos.
 * @param maxPoolSize tamaño máximo del pool de conexiones HikariCP.
 * @param connectionTimeoutMs tiempo máximo de espera para obtener una conexión en milisegundos.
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

    /**
     * Construye la URL de conexión JDBC para PostgreSQL usando el host, puerto y base de datos configurados.
     *
     * @return cadena de conexión JDBC con el formato {@code jdbc:postgresql://host:puerto/nombre}.
     */
    public String jdbcUrl() {
        return "jdbc:postgresql://%s:%d/%s".formatted(host, port, name);
    }

    /**
     * Devuelve una representación textual segura de las propiedades de conexión enmascarando la contraseña.
     *
     * @return resumen legible de la configuración JDBC con {@code password=****}.
     */
    @Override
    public String toString() {
        return "DbProperties[host=%s, port=%d, name=%s, user=%s, password=****, maxPoolSize=%d, connectionTimeoutMs=%d]"
                .formatted(host, port, name, user, maxPoolSize, connectionTimeoutMs);
    }
}
