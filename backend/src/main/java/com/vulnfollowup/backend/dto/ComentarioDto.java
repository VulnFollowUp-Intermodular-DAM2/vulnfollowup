package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Comentario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la entidad {@link Comentario}.
 * Utilizado tanto en creación ({@code POST /api/v1/comentarios}) como en respuesta de consultas ({@code GET}).
 *
 * @param id          identificador único del comentario en PostgreSQL.
 * @param hallazgoId  identificador obligatorio del hallazgo al que pertenece la nota técnica.
 * @param usuarioId   identificador del usuario autor (impuesto por {@code SecurityContextHelper} en HTTP).
 * @param autorNombre nombre legible del autor resuelto en la capa de servicio.
 * @param contenido   texto de la nota técnica o comentario registrado sobre el hallazgo.
 * @param creadoEn    marca temporal UTC de creación del comentario.
 */
public record ComentarioDto(
        Long id,

        @NotNull(message = "El campo 'hallazgoId' es obligatorio")
        Long hallazgoId,

        Long usuarioId,
        String autorNombre,

        @NotBlank(message = "El contenido del comentario es obligatorio")
        String contenido,

        OffsetDateTime creadoEn
) {

    /**
     * Convierte una entidad {@link Comentario} a su DTO de salida sin nombre de autor resuelto.
     *
     * @param c entidad {@link Comentario} recuperada desde base de datos.
     * @return DTO equivalente con {@code autorNombre} a {@code null}, o {@code null} si {@code c} es nulo.
     */
    public static ComentarioDto fromEntity(Comentario c) {
        return fromEntityEnriched(c, null);
    }

    /**
     * Convierte una entidad {@link Comentario} a su DTO de salida enriquecido con el nombre del autor.
     *
     * @param c entidad {@link Comentario} recuperada desde base de datos.
     * @param autorNombre nombre legible del usuario autor resuelto en la capa de servicio.
     * @return DTO enriquecido para la API REST, o {@code null} si {@code c} es nulo.
     */
    public static ComentarioDto fromEntityEnriched(Comentario c, String autorNombre) {
        if (c == null) {
            return null;
        }
        return new ComentarioDto(
                c.getId(),
                c.getHallazgoId(),
                c.getUsuarioId(),
                autorNombre,
                c.getContenido(),
                c.getCreadoEn()
        );
    }

    /**
     * Convierte este DTO en la entidad {@link Comentario} para su persistencia en la capa DAO.
     *
     * @return entidad de dominio {@link Comentario} con los datos del comentario.
     */
    public Comentario toEntity() {
        Comentario c = new Comentario();
        c.setId(this.id);
        c.setHallazgoId(this.hallazgoId);
        c.setUsuarioId(this.usuarioId);
        c.setContenido(this.contenido);
        c.setCreadoEn(this.creadoEn);
        return c;
    }
}
