package com.vulnfollowup.backend.servicio;
import com.vulnfollowup.backend.dto.HealthResponseDto;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import org.slf4j.Logger;


/**
 * Servicio de verificación de salud del sistema encargado de comprobar conectividad física
 * contra PostgreSQL a través del pool {@link DataSource} (HikariCP) sin filtrar detalles de error al exterior.
 */
@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    // Evita que la petición se quede colgada si la base de datos no responde
    private static final int VALIDATION_TIMEOUT_SECONDS = 2;

    private final DataSource dataSource;

    public HealthService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Comprueba la conectividad contra PostgreSQL mediante {@link Connection#isValid(int)}.
     *
     * @return {@link HealthResponseDto} con estado {@code UP} y catálogo de BD o {@code DEGRADED} ante cualquier fallo.
     */
    public HealthResponseDto checkHealth() {
        try (Connection conn = dataSource.getConnection()) {
            if (conn != null && conn.isValid(VALIDATION_TIMEOUT_SECONDS)) {
                return HealthResponseDto.up(conn.getCatalog());
            }

            log.warn("Comprobación de salud fallida: la conexión con la base de datos no es válida.");
            return HealthResponseDto.degraded();

            // Contempla cualquier otra excepción que pueda suceder al conectar, como Docker apagado
        } catch (Exception e) {
            log.error("Fallo de salud al comprobar conexión con la base de datos: {}", e.getMessage());
            return HealthResponseDto.degraded();
        }
    }
}





