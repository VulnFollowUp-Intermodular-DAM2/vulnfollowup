package com.vulnfollowup.backend.dto;


import com.vulnfollowup.backend.modelo.ImportacionLote;

import java.time.OffsetDateTime;

/**
 * DTO inmutable de salida para exponer el estado y las métricas de un lote importación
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
)
{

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
