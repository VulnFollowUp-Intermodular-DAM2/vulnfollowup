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

    //Factoria para mapear una entidad Remediacion a su DTO de salida basico
    public static RemediacionResponseDto fromEntity(Remediacion r) {
        return fromEntityEnriched(r, null, null, null);
    }

    //Factoria enriquecida con el estado actual del hallazgo y los nombres de usuario del tecnico y verificador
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
