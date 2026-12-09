package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Vulnerabilidad;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la entidad {@link Vulnerabilidad}.
 * Utilizado tanto para recibir nuevas vulnerabilidades ({@code POST}) como para responder consultas ({@code GET}).
 *
 * @param id              identificador único de la vulnerabilidad en PostgreSQL.
 * @param cveId           código CVE normalizado en mayúsculas (por ejemplo {@code CVE-2024-1234}).
 * @param titulo          título descriptivo resumido de la vulnerabilidad.
 * @param descripcion     descripción técnica detallada del fallo de seguridad y su impacto.
 * @param vectorCvss      cadena vectorial CVSS asociada a la evaluación de riesgo.
 * @param puntuacionCvss  puntuación numérica CVSS comprendida en el intervalo {@code [0.0, 10.0]}.
 * @param severidad       nivel de severidad admitido ({@code INFORMATIVA}, {@code BAJA}, {@code MEDIA}, {@code ALTA}, {@code CRITICA}).
 * @param publicadaEn     fecha oficial de publicación de la vulnerabilidad.
 * @param creadoEn        marca temporal UTC de alta del registro en catálogo.
 * @param actualizadoEn   marca temporal UTC de última actualización del registro.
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

    /**
     * Convierte una entidad {@link Vulnerabilidad} en su DTO equivalente.
     *
     * @param v entidad {@link Vulnerabilidad} recuperada desde base de datos, o {@code null}.
     * @return DTO equivalente para respuestas REST, o {@code null} si {@code v} es nulo.
     */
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

    /**
     * Convierte este DTO en una entidad {@link Vulnerabilidad} lista para su persistencia en la capa DAO.
     *
     * @return entidad de dominio {@link Vulnerabilidad} con los datos volcados desde este registro.
     */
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
