package com.vulnfollowup.backend.conexion;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Componente centralizado de conexión a PostgreSQL mediante pool HikariCP.
 *
 * Seguridad y configuración externalizada (12-Factor App / OWASP):
 * - NO contiene puertos, hosts, usuarios ni contraseñas hardcodeados en el código fuente.
 * - Todas las propiedades obligatorias son inyectadas por Spring Boot desde el entorno externo
 *   (variables de entorno del servidor de Sistemas, archivo externo de producción o '.env' local no versionado).
 * - Política Fail-Fast: si falta o está vacía cualquier propiedad obligatoria, la aplicación
 *   aborta el arranque de inmediato en lugar de utilizar valores por defecto inseguros.
 */
@Component
public class DatabaseConnection {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnection.class);

    // Pool central único gestionado por el ciclo de vida de Spring (@Component / @PreDestroy)
    private static volatile HikariDataSource dataSource;

    public DatabaseConnection(
            @Value("${vulnfollowup.db.host}") String host,
            @Value("${vulnfollowup.db.port}") String port,
            @Value("${vulnfollowup.db.name}") String dbName,
            @Value("${vulnfollowup.db.user}") String user,
            @Value("${vulnfollowup.db.password}") String password,
            @Value("${vulnfollowup.db.pool.max-size}") int maxPoolSize,
            @Value("${vulnfollowup.db.pool.min-idle}") int minIdle,
            @Value("${vulnfollowup.db.pool.timeout-ms}") long connectionTimeoutMs,
            @Value("${vulnfollowup.db.pool.name}") String poolName
    ) {
        String validHost = requireNonBlank(host, "vulnfollowup.db.host (DB_HOST)");
        String validPort = requireValidPort(port, "vulnfollowup.db.port (DB_PORT)");
        String validDbName = requireNonBlank(dbName, "vulnfollowup.db.name (DB_NAME)");
        String validUser = requireNonBlank(user, "vulnfollowup.db.user (POSTGRES_USER)");
        String validPassword = requireNonBlank(password, "vulnfollowup.db.password (POSTGRES_PASSWORD)");

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(String.format("jdbc:postgresql://%s:%s/%s", validHost, validPort, validDbName));
        config.setUsername(validUser);
        config.setPassword(validPassword);
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(minIdle);
        config.setConnectionTimeout(connectionTimeoutMs);
        config.setPoolName(poolName);

        dataSource = new HikariDataSource(config);
        log.info("Pool de conexiones '{}' inicializado correctamente mediante configuración externalizada.", poolName);
    }

    /**
     * Obtiene una conexión activa del pool central HikariCP para la capa DAO (JDBC puro).
     */
    public static Connection getConnection() throws SQLException {
        HikariDataSource pool = Optional.ofNullable(dataSource)
                .orElseThrow(() -> new SQLException("El pool de conexiones HikariCP no está inicializado."));
        return pool.getConnection();
    }

    /**
     * Cierra limpiamente el pool HikariCP cuando se detiene el servidor Spring Boot,
     * evitando conexiones huérfanas en PostgreSQL.
     */
    @PreDestroy
    public void cerrarPool() {
        Optional.ofNullable(dataSource)
                .filter(pool -> !pool.isClosed())
                .ifPresent(pool -> {
                    log.info("Cerrando pool de conexiones '{}' de forma segura...", pool.getPoolName());
                    pool.close();
                });
    }

    private static String requireNonBlank(String value, String propertyName) {
        return Optional.ofNullable(value)
                .map(String::trim)
                .filter(v -> !v.isEmpty())
                .orElseThrow(() -> new IllegalStateException(
                        "Error crítico de configuración: falta la propiedad obligatoria '" + propertyName
                                + "'. Defínela en el entorno o archivo de configuración externo."));
    }

    private static String requireValidPort(String value, String propertyName) {
        return Optional.of(requireNonBlank(value, propertyName))
                .filter(p -> p.matches("\\d{1,5}"))
                .filter(p -> {
                    int portNum = Integer.parseInt(p);
                    return portNum >= 1 && portNum <= 65535;
                })
                .orElseThrow(() -> new IllegalStateException(
                        "Error crítico de configuración: valor de puerto inválido en '" + propertyName + "'."));
    }
}

