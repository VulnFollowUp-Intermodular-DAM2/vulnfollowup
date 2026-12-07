package com.vulnfollowup.backend.dto;

/**
 * DTO inmutable con las métricas concurrentes en tiempo real del motor de generación de informes.
 * Refleja los contadores atómicos ({@code AtomicInteger}) y el estado de la cola acotada y el pool.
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
