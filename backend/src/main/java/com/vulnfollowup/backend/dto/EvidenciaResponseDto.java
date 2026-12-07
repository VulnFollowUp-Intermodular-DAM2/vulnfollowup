package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Evidencia;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para la entidad Evidencia.
 * Expone los metadatos de trazabilidad, ruta y hash SHA-256 calculado.
 */
public record EvidenciaResponseDto(
        Long id,
        Long hallazgoId,
        Long remediacionId,
        String nombreFichero,
        String hashSha256,
        String tipoMime,
        String rutaAlmacenamiento,
        Long tamanoBytes,
        Long subidoPor,
        String subidoPorNombre,
        OffsetDateTime subidoEn
) {

    /**
     * Convierte una entidad {@link Evidencia} a su DTO de salida sin nombre de usuario resuelto.
     *
     * @param ev entidad {@link Evidencia} recuperada desde la capa DAO.
     * @return DTO equivalente con {@code subidoPorNombre} a {@code null}, o {@code null} si {@code ev} es nulo.
     */
    public static EvidenciaResponseDto fromEntity(Evidencia ev) {
        return fromEntityEnriched(ev, null);
    }

    /**
     * Convierte una entidad {@link Evidencia} a su DTO de salida enriquecido con el nombre de quien la subió.
     *
     * @param ev entidad {@link Evidencia} recuperada desde la capa DAO.
     * @param subidoPorNombre nombre legible del usuario que registró o subió la evidencia.
     * @return DTO enriquecido para respuestas REST, o {@code null} si {@code ev} es nulo.
     */
    public static EvidenciaResponseDto fromEntityEnriched(Evidencia ev, String subidoPorNombre) {
        if (ev == null) {
            return null;
        }
        return new EvidenciaResponseDto(
                ev.getId(),
                ev.getHallazgoId(),
                ev.getRemediacionId(),
                ev.getNombreFichero(),
                ev.getHashSha256(),
                ev.getTipoMime(),
                ev.getRutaAlmacenamiento(),
                ev.getTamanoBytes(),
                ev.getSubidoPor(),
                subidoPorNombre,
                ev.getSubidoEn()
        );
    }
}
