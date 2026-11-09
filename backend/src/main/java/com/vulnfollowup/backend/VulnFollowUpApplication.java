package com.vulnfollowup.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

/**
 * Punto de entrada principal de la aplicación Spring Boot VulnFollowUp Backend.
 * Se excluye explícitamente DataSourceAutoConfiguration para mantener el control
 * de conexiones mediante DatabaseConnection (HikariCP + .env) con JDBC puro.
 */
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
public class VulnFollowUpApplication {

    public static void main(String[] args) {
        SpringApplication.run(VulnFollowUpApplication.class, args);
    }
}
