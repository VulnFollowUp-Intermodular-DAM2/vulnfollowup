package com.vulnfollowup.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;


/**
 * Configuración del pool de hilos dedicado para tareas pesadas en segundo plano
 * (como la importacion masiva de lotes JSON)
 *
 * - Usa ThreadPoolTaskExecutor de Spring con cola acotada (proteccion frente a saturación de RAM).
 * -Gestiona el apagado ordenado automaticamente al detener la aplicación
 *
 */

@Configuration(proxyBeanMethods = false)
public class AsyncConfig {

@Bean(name = "importacionExecutor")

public Executor importacionExecutor(){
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


