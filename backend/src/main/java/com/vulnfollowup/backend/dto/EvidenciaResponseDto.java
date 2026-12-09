package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Evidencia;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de salida para la entidad {@link Evidencia}.
 * Expone los metadatos de trazabilidad, ruta saneada y hash SHA-256 calculado en servidor.
 *
 * @param id                 identificador único de la evidencia en PostgreSQL.
 * @param hallazgoId         identificador del hallazgo al que está vinculada la evidencia.
 * @param remediacionId      identificador opcional de la remediación asociada, si procede.
 * @param nombreFichero      nombre saneado del fichero almacenado (protegido frente a Path Traversal).
 * @param hashSha256         huella criptográfica SHA-256 de 64 caracteres hexadecimales en minúscula.
 * @param tipoMime           tipo MIME declarado o detectado del archivo adjunto.
 * @param rutaAlmacenamiento ruta lógica o relativa donde se conserva el artefacto de evidencia.
 * @param tamanoBytes        tamaño exacto del contenido en bytes.
 * @param subidoPor          identificador del usuario autor resuelto de forma segura en backend.
 * @param subidoPorNombre    nombre legible del usuario que registró o subió la evidencia.
 * @param subidoEn           marca temporal UTC de registro de la evidencia.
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
