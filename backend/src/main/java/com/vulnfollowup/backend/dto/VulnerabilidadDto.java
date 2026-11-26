package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Vulnerabilidad;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la entidad Vulnerabilidad.
 * Utilizado tanto para recibir nuevas vulnerabilidades (POST) como para responder consultas (GET).
 */
public record VulnerabilidadDto(
        Long id,
        String cveId,
        String titulo,
        String descripcion,
        String vectorCvss,
        Double puntuacionCvss,
        String severidad,
        LocalDate publicadaEn,
        OffsetDateTime creadoEn,
        OffsetDateTime actualizadoEn
) {

    //Factoria para mapear una entidad de persistencia Vulnerabilidad a su DTO
    public static VulnerabilidadDto fromEntity(Vulnerabilidad v) {
        if (v == null) {
            return null;
        }
        return new VulnerabilidadDto(
                v.getId(),
                v.getCveId(),
                v.getTitulo(),
                v.getDescripcion(),
                v.getVectorCvss(),
                v.getPuntuacionCvss(),
                v.getSeveridad(),
                v.getPublicadaEn(),
                v.getCreadoEn(),
                v.getActualizadoEn()
        );
    }

    //Convierte el DTO a la entidad de persistencia Vulnerabilidad
    public Vulnerabilidad toEntity() {
        Vulnerabilidad v = new Vulnerabilidad();
        v.setId(this.id);
        v.setCveId(this.cveId);
        v.setTitulo(this.titulo);
        v.setDescripcion(this.descripcion);
        v.setVectorCvss(this.vectorCvss);
        v.setPuntuacionCvss(this.puntuacionCvss);
        v.setSeveridad(this.severidad);
        v.setPublicadaEn(this.publicadaEn);
        v.setCreadoEn(this.creadoEn);
        v.setActualizadoEn(this.actualizadoEn);
        return v;
    }
}
