package com.vulnfollowup.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Clase principal de arranque de Spring Boot para el servidor API REST de VulnFollowUp.
 *
 * El bean javax.sql.DataSource respaldado por HikariCP es declarado en DataSourceConfig
 * e inyectado por constructor en la capa DAO JDBC.
 */
@SpringBootApplication
public class VulnFollowUpApplication {

    /**
     * Punto de entrada principal que arranca el contexto de Spring Boot y el servidor embebido HTTPS.
     *
     * @param args argumentos de línea de comandos recibidos al iniciar la JVM.
     */
    public static void main(String[] args) {
        SpringApplication.run(VulnFollowUpApplication.class, args);
    }
}
