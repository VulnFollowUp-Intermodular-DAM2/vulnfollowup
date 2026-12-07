package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Remediacion;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para la entidad Remediacion.
 * Expone los detalles del plan de accion, fechas y estado de doble verificacion enriquecidos con nombres legibles.
 */
public record RemediacionResponseDto(
        Long id,
        Long hallazgoId,
        String hallazgoEstado,
        String planAccion,
        LocalDate fechaLimite,
        OffsetDateTime aplicadaEn,
        Long remediadoPor,
        String remediadoPorNombre,
        boolean verificado,
        Long verificadoPor,
        String verificadoPorNombre,
        OffsetDateTime verificadoEn,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn
) {

    /**
     * Convierte una entidad {@link Remediacion} a su DTO de salida básico sin metadatos enriquecidos.
     *
     * @param r entidad {@link Remediacion} recuperada desde la capa DAO.
     * @return DTO básico equivalente, o {@code null} si {@code r} es nulo.
     */
    public static RemediacionResponseDto fromEntity(Remediacion r) {
        return fromEntityEnriched(r, null, null, null);
    }

    /**
     * Convierte una entidad {@link Remediacion} en su DTO enriquecido con el estado del hallazgo y nombres de usuarios.
     *
     * @param r entidad {@link Remediacion} recuperada desde la capa DAO.
     * @param hallazgoEstado estado actual del hallazgo asociado.
     * @param remediadoPorNombre nombre del técnico que registró la remediación.
     * @param verificadoPorNombre nombre del usuario que completó la doble verificación.
     * @return DTO enriquecido para respuestas REST, o {@code null} si {@code r} es nulo.
     */
    public static RemediacionResponseDto fromEntityEnriched(Remediacion r, String hallazgoEstado,
                                                              String remediadoPorNombre, String verificadoPorNombre) {
        if (r == null) {
            return null;
        }
        return new RemediacionResponseDto(
                r.getId(),
                r.getHallazgoId(),
                hallazgoEstado,
                r.getPlanAccion(),
                r.getFechaLimite(),
                r.getAplicadaEn(),
                r.getRemediadoPor(),
                remediadoPorNombre,
                r.isVerificado(),
                r.getVerificadoPor(),
                verificadoPorNombre,
                r.getVerificadoEn(),
                r.getCreadoEn(),
                r.getActualizadoEn()
        );
    }
}
