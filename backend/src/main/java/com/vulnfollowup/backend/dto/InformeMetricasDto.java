package com.vulnfollowup.backend.dto;

/**
 * DTO inmutable con las métricas concurrentes en tiempo real del motor de generación de informes.
 * Refleja los contadores atómicos ({@code AtomicInteger}) y el estado de la cola acotada y el pool.
 *
 * @param totalSolicitados       total histórico de informes aceptados en el servicio.
 * @param enCola                 número actual de tareas esperando turno en la cola acotada.
 * @param generandoActivos       número actual de informes siendo generados por los workers.
 * @param completados            total acumulado de informes generados con éxito.
 * @param fallidos               total acumulado de generaciones terminadas con error.
 * @param rechazadosPorColaLlena total acumulado de solicitudes rechazadas con {@code 429} por saturación de cola.
 * @param capacidadMaximaCola    capacidad máxima configurada en la {@code ArrayBlockingQueue} de entrada.
 * @param hilosPoolActivos       hilos workers activos actualmente en el {@code ThreadPoolExecutor}.
 * @param tamanoMaximoPool       tamaño máximo de hilos workers configurado en el pool.
 * @param informesEnMemoria      cantidad actual de informes cacheados en memoria disponibles para consulta/descarga.
 */
public record InformeMetricasDto(
        int totalSolicitados,
        int enCola,
        int generandoActivos,
        int completados,
        int fallidos,
        int rechazadosPorColaLlena,
        int capacidadMaximaCola,
        int hilosPoolActivos,
        int tamanoMaximoPool,
        int informesEnMemoria
) {
}
