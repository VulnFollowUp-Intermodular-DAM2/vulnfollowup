package com.vulnfollowup.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * DTO inmutable de salida con el estado actual y metadatos de una tarea de generación de informe.
 *
 * @param id                  identificador único UUID de la tarea de generación del informe.
 * @param formato             formato generado ({@code PDF} o {@code CSV}).
 * @param titulo              título aplicado en la cabecera del documento.
 * @param estado              estado actual en cola ({@code EN_COLA}, {@code GENERANDO}, {@code COMPLETADO} o {@code FALLIDO}).
 * @param solicitadoPor       identificador del usuario solicitante resuelto mediante {@code SecurityContextHelper}.
 * @param solicitadoPorNombre nombre legible del usuario solicitante.
 * @param nombreArchivo       nombre de fichero sugerido para la descarga HTTP.
 * @param tamanoBytes         tamaño binario resultante una vez completada la generación.
 * @param mensajeError        detalle del error cuando el estado es {@code FALLIDO}; omitido si es {@code null}.
 * @param creadoEn            marca temporal UTC de recepción de la solicitud.
 * @param finalizadoEn        marca temporal UTC de finalización o fallo de la generación.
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
