package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Hallazgo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para la entidad Hallazgo.
 * Proporciona la informacion completa del hallazgo registrado, enriquecida con
 * identificadores y descripciones relevantes para la API REST.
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

    //Factoria para convertir una entidad de persistencia Hallazgo a su DTO de salida
    public static HallazgoResponseDto fromEntity(Hallazgo h) {
        return fromEntityEnriched(h, null, null);
    }

    //Factoria que permite enriquecer el DTO con el nombre del activo y el CVE de la vulnerabilidad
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
