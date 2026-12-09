package com.vulnfollowup.backend.config.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

/**
 * Procesador temprano del entorno de Spring Boot encargado de inyectar la configuración
 * externa de infraestructura antes de que se inicialice el contenedor de beans.
 * <p>
 * Se registra mediante {@code META-INF/spring.factories} para ejecutarse en la fase
 * {@code bootstrap} del arranque, delegando en {@link XMLConfigurationLoader} la validación
 * XSD de {@code infra-config/infraestructura.xml} y la lectura de credenciales en {@code secrets/}.
 * </p>
 * <p>
 * Registra las propiedades resultantes ({@code server.port}, {@code server.ssl.*} y {@code app.db.*})
 * con la máxima prioridad ({@code addFirst}) en el {@link ConfigurableEnvironment}, garantizando
 * que Tomcat arranque directamente bajo HTTPS y que HikariCP disponga de los parámetros de conexión.
 * </p>
 */
public class XMLEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "xmlInfraestructuraConfig";

    /**
     * Invoca {@link XMLConfigurationLoader#loadProperties()} en la fase temprana del entorno Spring e inserta
     * las propiedades resultantes con máxima prioridad en {@code environment}.
     *
     * @param environment entorno configurable de Spring Boot previo a la creación de beans.
     * @param application instancia de la aplicación Spring Boot en fase de arranque.
     */
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        XMLConfigurationLoader loader = new XMLConfigurationLoader();
        Map<String, Object> properties = loader.loadProperties();
        environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, properties));
    }
}
