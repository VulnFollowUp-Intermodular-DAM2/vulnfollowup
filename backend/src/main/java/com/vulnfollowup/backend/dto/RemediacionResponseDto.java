package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Remediacion;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para la entidad {@link Remediacion}.
 * Expone los detalles del plan de acción, fechas y estado de doble verificación enriquecidos con nombres legibles.
 *
 * @param id                  identificador único de la remediación en PostgreSQL.
 * @param hallazgoId          identificador del hallazgo al que responde el plan de remediación.
 * @param hallazgoEstado      estado actual del hallazgo asociado tras la operación.
 * @param planAccion          descripción técnica del plan o medida correctiva aplicada.
 * @param fechaLimite         fecha límite acordada para completar la remediación.
 * @param aplicadaEn          marca temporal UTC en la que se aplicó la medida técnica.
 * @param remediadoPor        identificador del usuario técnico que ejecutó o registró la remediación.
 * @param remediadoPorNombre  nombre legible del usuario técnico ejecutor.
 * @param verificado          indica si se completó la doble verificación cruzada.
 * @param verificadoPor       identificador del segundo usuario ({@code ADMIN} o {@code ANALYST}) que verificó la solución.
 * @param verificadoPorNombre nombre legible del usuario verificador.
 * @param verificadoEn        marca temporal UTC de confirmación de la doble verificación.
 * @param creadoEn            marca temporal UTC de creación del registro.
 * @param actualizadoEn       marca temporal UTC de última actualización del registro.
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
