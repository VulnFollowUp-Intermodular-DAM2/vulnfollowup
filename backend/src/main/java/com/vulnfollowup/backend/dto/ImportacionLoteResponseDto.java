package com.vulnfollowup.backend.dto;


import com.vulnfollowup.backend.modelo.ImportacionLote;

import java.time.OffsetDateTime;

/**
 * DTO inmutable de salida para exponer el estado y las métricas de un lote de importación masiva.
 *
 * @param id identificador del lote registrado en PostgreSQL.
 * @param nombreFichero nombre saneado del archivo JSON procesado.
 * @param totalRegistros número total de elementos leídos en el lote.
 * @param registrosExito número de registros persistidos correctamente.
 * @param registrosError número de registros con error cuando el lote falla y hace rollback.
 * @param estado estado actual del procesamiento ({@code EN_PROCESO}, {@code COMPLETADO} o {@code FALLIDO}).
 * @param detallesError descripción acotada del error si la importación falló.
 * @param ejecutadoPor identificador del usuario autenticado que inició la importación.
 * @param iniciadoEn fecha y hora de inicio del procesamiento.
 * @param finalizadoEn fecha y hora de finalización del procesamiento.
 */
public record ImportacionLoteResponseDto(
        Long id,
        String nombreFichero,
        int totalRegistros,
        int registrosExito,
        int registrosError,
        String estado,
        String detallesError,
        Long ejecutadoPor,
        OffsetDateTime iniciadoEn,
        OffsetDateTime finalizadoEn
) {

    /**
     * Convierte una entidad {@link ImportacionLote} en su DTO inmutable de respuesta REST.
     *
     * @param lote entidad de lote recuperada desde {@code ImportacionLoteDao}.
     * @return representación inmutable lista para serializar en JSON.
     */
    public static ImportacionLoteResponseDto desdeModelo(ImportacionLote lote) {
        return new ImportacionLoteResponseDto(
                lote.getId(),
                lote.getNombreFichero(),
                lote.getTotalRegistros(),
                lote.getRegistrosExito(),
                lote.getRegistrosError(),
                lote.getEstado(),
                lote.getDetallesError(),
                lote.getEjecutadoPor(),
                lote.getIniciadoEn(),
                lote.getFinalizadoEn()
        );
    }
}
