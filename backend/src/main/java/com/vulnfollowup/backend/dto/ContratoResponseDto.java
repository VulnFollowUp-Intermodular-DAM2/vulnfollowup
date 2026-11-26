package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Contrato;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para contratos TIC y su clasificacion de riesgo DORA.
 */
public record ContratoResponseDto(
        Integer id,
        Integer proveedorId,
        String proveedorNombre,
        String codigoReferencia,
        String descripcion,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        String nivelSla,
        boolean activo,
        String estadoDora,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn
) {

    //Factoria basica entidad -> DTO
    public static ContratoResponseDto fromEntity(Contrato c) {
        return fromEntityEnriched(c, null, null);
    }

    //Factoria enriquecida con el nombre del proveedor TIC y el estado de riesgo DORA calculado
    public static ContratoResponseDto fromEntityEnriched(Contrato c, String proveedorNombre, String estadoDora) {
        if (c == null) {
            return null;
        }
        return new ContratoResponseDto(
                c.getId(),
                c.getProveedorId(),
                proveedorNombre,
                c.getCodigoReferencia(),
                c.getDescripcion(),
                c.getFechaInicio(),
                c.getFechaFin(),
                c.getNivelSla(),
                c.isActivo(),
                estadoDora,
                c.getCreadoEn(),
                c.getActualizadoEn()
        );
    }
}
