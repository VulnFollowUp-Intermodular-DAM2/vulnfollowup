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

    /**
     * Convierte una entidad {@link Contrato} en su DTO básico sin datos enriquecidos del proveedor ni estado DORA.
     *
     * @param c entidad {@link Contrato} recuperada desde la capa DAO.
     * @return DTO equivalente con {@code proveedorNombre} y {@code estadoDora} a {@code null}, o {@code null} si {@code c} es nulo.
     */
    public static ContratoResponseDto fromEntity(Contrato c) {
        return fromEntityEnriched(c, null, null);
    }

    /**
     * Convierte una entidad {@link Contrato} en su DTO enriquecido con el nombre del proveedor TIC y la alerta DORA.
     *
     * @param c entidad {@link Contrato} recuperada desde la capa DAO.
     * @param proveedorNombre nombre legible del proveedor asociado.
     * @param estadoDora clasificación de riesgo o alerta DORA calculada en servicio.
     * @return DTO enriquecido para respuestas REST, o {@code null} si {@code c} es nulo.
     */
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
