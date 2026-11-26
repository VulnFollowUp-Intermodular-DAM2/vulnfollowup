package com.vulnfollowup.backend;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Utilidad auxiliar exclusiva para pruebas automatizadas de integracion JDBC contra PostgreSQL.
 * Lee las credenciales locales de '.env' o variables de entorno (sin contraseñas hardcodeadas)
 * y devuelve Optional.empty() si la base de datos en Docker no esta levantada.
 */
public final class PostgresTestSupport {

    private PostgresTestSupport() {
    }

    public static Optional<HikariDataSource> tryCreateDataSource() {
        Map<String, String> env = cargarEnvLocal();
        String host = env.getOrDefault("DB_HOST", "127.0.0.1");
        String port = env.getOrDefault("DB_PORT", env.getOrDefault("POSTGRES_PORT", "5433"));
        String dbName = env.getOrDefault("DB_NAME", env.getOrDefault("POSTGRES_DB", "vulnfollowup_dev"));
        String user = env.getOrDefault("POSTGRES_USER", "vulnfollowup_local_user");
        String password = env.getOrDefault("POSTGRES_PASSWORD", "");

        if (password.isBlank()) {
            return Optional.empty();
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:postgresql://" + host + ":" + port + "/" + dbName);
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

    private static Map<String, String> cargarEnvLocal() {
        Map<String, String> valores = new HashMap<>(System.getenv());
        Path[] candidatos = new Path[]{
                Paths.get(".env"),
                Paths.get("../.env"),
                Paths.get("../../.env")
        };
        for (Path ruta : candidatos) {
            if (Files.isRegularFile(ruta)) {
                try {
                    for (String linea : Files.readAllLines(ruta)) {
                        String limpia = linea.trim();
                        if (limpia.isEmpty() || limpia.startsWith("#")) {
                            continue;
                        }
                        int idx = limpia.indexOf('=');
                        if (idx > 0) {
                            String clave = limpia.substring(0, idx).trim();
                            String valor = limpia.substring(idx + 1).trim();
                            valores.putIfAbsent(clave, valor);
                        }
                    }
                    break;
                } catch (IOException ignored) {
                    // Si no puede leerse este candidato, probamos el siguiente
                }
            }
        }
        return valores;
    }
}
