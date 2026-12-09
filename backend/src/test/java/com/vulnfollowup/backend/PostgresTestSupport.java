package com.vulnfollowup.backend;

import com.vulnfollowup.backend.config.bootstrap.XMLConfigurationLoader;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.util.Map;
import java.util.Optional;

/**
 * Utilidad auxiliar exclusiva para pruebas automatizadas de integración JDBC contra PostgreSQL.
 * Carga la configuración validada desde {@code infra-config/infraestructura.xml} y {@code secrets/db_password.txt}
 * mediante {@link XMLConfigurationLoader}, devolviendo {@link Optional#empty()} si faltan secretos o Docker está apagado.
 */
public final class PostgresTestSupport {

    private PostgresTestSupport() {
    }

    /**
     * Intenta construir un pool {@link HikariDataSource} leyendo la configuración XML/secretos
     * y comprobando conectividad física real con PostgreSQL.
     *
     * @return {@link Optional} con el {@link HikariDataSource} operativo, o {@link Optional#empty()} si no hay conexión o configuración.
     */
    public static Optional<HikariDataSource> tryCreateDataSource() {
        Map<String, Object> props;
        try {
            props = new XMLConfigurationLoader().loadProperties();
        } catch (Exception e) {
            return Optional.empty();
        }

        String jdbcUrl = String.valueOf(props.getOrDefault("app.db.url", ""));
        String user = String.valueOf(props.getOrDefault("app.db.user", ""));
        String password = String.valueOf(props.getOrDefault("app.db.password", ""));

        if (jdbcUrl.isBlank() || user.isBlank() || password.isBlank()) {
            return Optional.empty();
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(3);
        config.setConnectionTimeout(3000);
        config.setInitializationFailTimeout(2000);

        try {
            HikariDataSource ds = new HikariDataSource(config);
            try (Connection conn = ds.getConnection()) {
                if (conn != null && conn.isValid(2)) {
                    return Optional.of(ds);
                }
            }
            ds.close();
            return Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
