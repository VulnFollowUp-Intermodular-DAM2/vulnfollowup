package com.vulnfollowup.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

/**
 * Clase principal de arranque de Spring Boot para el servidor API REST de VulnFollowUp.
 *
 * Decision de diseno clave:
 * - Se excluye explicitamente 'DataSourceAutoConfiguration.class' de la autoconfiguracion de Spring Boot.
 * - Motivo: nuestro proyecto gestiona el acceso a PostgreSQL mediante JDBC puro y un pool centralizado
 *   con HikariCP en 'DatabaseConnection.java', leyendo credenciales dinamicamente del archivo local '.env'.
 * - De este modo evitamos que Spring Boot intente inicializar un DataSource automatico en reposo
 *   y mantenemos el control absoluto de las conexiones en la capa DAO.
 */
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
public class VulnFollowUpApplication {

    //Metodo main: punto de entrada estandar que arranca el contexto de Spring Boot y el servidor web Tomcat
    public static void main(String[] args) {
        SpringApplication.run(VulnFollowUpApplication.class, args);
    }
}
