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

    //Factoria basica entidad -> DTO
    public static EvidenciaResponseDto fromEntity(Evidencia ev) {
        return fromEntityEnriched(ev, null);
    }

    //Factoria enriquecida con el nombre de usuario que subio la evidencia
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
