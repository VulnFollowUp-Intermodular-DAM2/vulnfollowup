package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Comentario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) para la entidad Comentario.
 * Utilizado tanto en creacion (POST /api/v1/comentarios) como en respuesta de consultas (GET).
 */
public class ComentarioDto {

    private Long id;

    @NotNull(message = "El campo 'hallazgoId' es obligatorio")
    private Long hallazgoId;

    private Long usuarioId;

    private String autorNombre;

    @NotBlank(message = "El contenido del comentario es obligatorio")
    private String contenido;

    private OffsetDateTime creadoEn;

    public ComentarioDto() {
    }

    //Factoria basica entidad -> DTO
    public static ComentarioDto fromEntity(Comentario c) {
        if (c == null) {
            return null;
        }
        ComentarioDto dto = new ComentarioDto();
        dto.setId(c.getId());
        dto.setHallazgoId(c.getHallazgoId());
        dto.setUsuarioId(c.getUsuarioId());
        dto.setContenido(c.getContenido());
        dto.setCreadoEn(c.getCreadoEn());
        return dto;
    }

    //Factoria enriquecida con el nombre de usuario del autor del comentario
    public static ComentarioDto fromEntityEnriched(Comentario c, String autorNombre) {
        ComentarioDto dto = fromEntity(c);
        if (dto != null) {
            dto.setAutorNombre(autorNombre);
        }
        return dto;
    }

    //Convierte este DTO en la entidad POJO de persistencia
    public Comentario toEntity() {
        Comentario c = new Comentario();
        c.setId(this.id);
        c.setHallazgoId(this.hallazgoId);
        c.setUsuarioId(this.usuarioId);
        c.setContenido(this.contenido);
        c.setCreadoEn(this.creadoEn);
        return c;
    }

    //Getters y setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getHallazgoId() {
        return hallazgoId;
    }

    public void setHallazgoId(Long hallazgoId) {
        this.hallazgoId = hallazgoId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getAutorNombre() {
        return autorNombre;
    }

    public void setAutorNombre(String autorNombre) {
        this.autorNombre = autorNombre;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(OffsetDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }
}
