package com.vulnfollowup.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * DTO inmutable de salida con el estado actual y metadatos de una tarea de generación de informe.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InformeEstadoDto(
        UUID id,
        String formato,
        String titulo,
        String estado,
        Long solicitadoPor,
        String solicitadoPorNombre,
        String nombreArchivo,
        Long tamanoBytes,
        String mensajeError,
        OffsetDateTime creadoEn,
        OffsetDateTime finalizadoEn
) {
}
