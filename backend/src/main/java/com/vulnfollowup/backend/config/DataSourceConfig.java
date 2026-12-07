package com.vulnfollowup.backend.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Configuración del bean DataSource respaldado por HikariCP para la capa DAO JDBC.
 *
 * - Expone la interfaz estándar javax.sql.DataSource para inyección por constructor.
 * - Spring infiere automáticamente el cierre (close()) de HikariDataSource al detener el contexto.
 * - Fail-fast: si PostgreSQL no es alcanzable al arrancar, falla la creación del bean.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DbProperties.class)
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    /**
     * Crea y configura el bean {@link DataSource} respaldado por HikariCP a partir de las propiedades validadas.
     *
     * @param properties propiedades tipadas de conexión a PostgreSQL ({@code app.db.*}).
     * @return pool de conexiones {@link DataSource} listo para ser inyectado en la capa DAO JDBC.
     */
    @Bean
    DataSource dataSource(DbProperties properties) {
        var config = new HikariConfig();
        config.setJdbcUrl(properties.jdbcUrl());
        config.setUsername(properties.user());
        config.setPassword(properties.password());
        config.setMaximumPoolSize(properties.maxPoolSize());
        config.setConnectionTimeout(properties.connectionTimeoutMs());
        config.setInitializationFailTimeout(1);

        var dataSource = new HikariDataSource(config);
        log.info("Pool de conexiones HikariCP inicializado correctamente mediante DataSource gestionado por Spring.");
        return dataSource;
    }
}
