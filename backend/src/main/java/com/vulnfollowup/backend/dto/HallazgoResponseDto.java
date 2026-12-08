package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Hallazgo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para la entidad {@link Hallazgo}.
 * Proporciona la información completa del hallazgo registrado, enriquecida con
 * identificadores y descripciones relevantes para la API REST.
 *
 * @param id                identificador único del hallazgo en PostgreSQL.
 * @param activoId          identificador del activo tecnológico afectado.
 * @param activoNombre      nombre legible del activo tecnológico afectado.
 * @param vulnerabilidadId  identificador numérico de la vulnerabilidad detectada.
 * @param vulnerabilidadCve código CVE de la vulnerabilidad asociada.
 * @param estado            estado en el ciclo de vida ({@code ABIERTO}, {@code EN_REVISION}, {@code EN_REMEDIACION}, {@code RESUELTO}, etc.).
 * @param prioridad         nivel de prioridad de atención ({@code BAJA}, {@code MEDIA}, {@code ALTA}, {@code URGENTE}).
 * @param detectadoEn       marca temporal UTC de detección inicial del hallazgo.
 * @param asignadoA         identificador del analista o usuario asignado, si existe.
 * @param fechaLimite       fecha límite objetivo para completar la remediación.
 * @param creadoEn          marca temporal UTC de creación del registro.
 * @param actualizadoEn     marca temporal UTC de última actualización del hallazgo.
 */
public record HallazgoResponseDto(
        Long id,
        Long activoId,
        String activoNombre,
        Long vulnerabilidadId,
        String vulnerabilidadCve,
        String estado,
        String prioridad,
        OffsetDateTime detectadoEn,
        Long asignadoA,
        LocalDate fechaLimite,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn
) {

    /**
     * Convierte una entidad {@link Hallazgo} a su DTO básico sin nombre de activo ni identificador CVE resuelto.
     *
     * @param h entidad {@link Hallazgo} recuperada desde base de datos.
     * @return DTO básico equivalente, o {@code null} si {@code h} es nulo.
     */
    public static HallazgoResponseDto fromEntity(Hallazgo h) {
        return fromEntityEnriched(h, null, null);
    }

    /**
     * Convierte una entidad {@link Hallazgo} en su DTO enriquecido con el nombre del activo y el código CVE.
     *
     * @param h entidad {@link Hallazgo} recuperada desde base de datos.
     * @param activoNombre nombre legible del activo afectado.
     * @param cveId identificador CVE de la vulnerabilidad asociada.
     * @return DTO enriquecido para respuestas REST, o {@code null} si {@code h} es nulo.
     */
    public static HallazgoResponseDto fromEntityEnriched(Hallazgo h, String activoNombre, String cveId) {
        if (h == null) {
            return null;
        }
        return new HallazgoResponseDto(
                h.getId(),
                h.getActivoId(),
                activoNombre,
                h.getVulnerabilidadId(),
                cveId,
                h.getEstado(),
                h.getPrioridad(),
                h.getDetectadoEn(),
                h.getAsignadoA(),
                h.getFechaLimite(),
                h.getCreadoEn(),
                h.getActualizadoEn()
        );
    }
}
