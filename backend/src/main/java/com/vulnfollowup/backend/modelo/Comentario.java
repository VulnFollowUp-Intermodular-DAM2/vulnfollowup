package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla {@code comentarios} de PostgreSQL.
 *
 * En el enfoque JDBC con patrón DAO (sin JPA/Hibernate) y Capas Cerradas:
 * <ul>
 *   <li>Actúa únicamente como contenedor interno de datos en memoria (sin anotaciones {@code @Entity}).</li>
 *   <li>Registra la trazabilidad de notas técnicas y comunicación interna sobre un hallazgo.</li>
 * </ul>
 */
public class Comentario {

    //1. Atributos que reflejan las columnas de la tabla 'comentarios' en PostgreSQL (V004)

    //clave primaria autoincremental de 64 bits (bigserial en PostgreSQL)
    private Long id;

    //clave foranea al hallazgo sobre el que se deja el comentario
    private Long hallazgoId;

    //clave foranea al usuario autor de la nota (puede ser null si el usuario fue eliminado)
    private Long usuarioId;

    //texto tecnico del comentario o anotacion de auditoria
    private String contenido;

    //marca temporal de creacion gestionada por PostgreSQL
    private OffsetDateTime creadoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Comentario() {
    }

    /**
     * Crea una nueva instancia {@link Comentario} con los datos mínimos de negocio para persistirla.
     *
     * @param hallazgoId identificador del hallazgo al que pertenece la nota técnica.
     * @param usuarioId  identificador del usuario autor del comentario.
     * @param contenido  texto de la nota o comentario registrado.
     */
    public Comentario(Long hallazgoId, Long usuarioId, String contenido) {
        this.hallazgoId = hallazgoId;
        this.usuarioId = usuarioId;
        this.contenido = contenido;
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

    @Override
    public String toString() {
        return "Comentario{" +
                "id=" + id +
                ", hallazgoId=" + hallazgoId +
                ", usuarioId=" + usuarioId +
                ", creadoEn=" + creadoEn +
                '}';
    }
}
