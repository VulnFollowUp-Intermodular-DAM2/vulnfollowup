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

    //Metodo main: punto de entrada estandar que arranca el contexto de Spring Boot y el servidor web Tomcat
    public static void main(String[] args) {
        SpringApplication.run(VulnFollowUpApplication.class, args);
    }
}
