package com.vulnfollowup.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;


/**
 * Configuración del pool de hilos dedicado para tareas pesadas en segundo plano
 * (como la importación masiva de lotes JSON).
 * <ul>
 *   <li>Usa {@link ThreadPoolTaskExecutor} con cola acotada para proteger la memoria frente a ráfagas.</li>
 *   <li>Gestiona el apagado ordenado automáticamente al detener la aplicación.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
public class AsyncConfig {

    /**
     * Crea y configura el ejecutor asíncrono {@code importacionExecutor} para el procesamiento de lotes.
     *
     * @return instancia {@link Executor} inicializada y con cola acotada.
     */
    @Bean(name = "importacionExecutor")
    public Executor importacionExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("import-lote.");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}


