package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Contrato;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para contratos TIC y su clasificación de riesgo DORA.
 *
 * @param id               identificador único del contrato en PostgreSQL.
 * @param proveedorId      identificador del proveedor TIC titular del contrato.
 * @param proveedorNombre  nombre legible del proveedor TIC resuelto en la capa de servicio.
 * @param codigoReferencia código único de referencia contractual normalizado en mayúsculas.
 * @param descripcion      descripción general del alcance o servicio cubierto por el contrato.
 * @param fechaInicio      fecha de entrada en vigor del contrato.
 * @param fechaFin         fecha prevista de finalización o vencimiento del contrato.
 * @param nivelSla         acuerdo de nivel de servicio (SLA) comprometido.
 * @param activo           indica si el contrato continúa activo en el sistema.
 * @param estadoDora       clasificación de vigencia DORA ({@code VIGENTE}, {@code PROXIMO_A_VENCER}, {@code VENCIDO} o {@code INACTIVO}).
 * @param creadoEn         marca temporal UTC de alta del registro.
 * @param actualizadoEn    marca temporal UTC de última actualización del registro.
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
