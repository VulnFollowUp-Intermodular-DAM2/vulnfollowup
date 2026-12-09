package com.vulnfollowup.backend.modelo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla {@code remediaciones} de PostgreSQL.
 *
 * En el enfoque JDBC con patrón DAO (sin JPA/Hibernate) y Capas Cerradas:
 * <ul>
 *   <li>Actúa únicamente como contenedor interno de datos en memoria (sin anotaciones {@code @Entity}).</li>
 *   <li>Modela las acciones técnicas, fechas límite y doble verificación aplicadas para mitigar un hallazgo.</li>
 * </ul>
 */
public class Remediacion {

    //1. Atributos que reflejan las columnas de la tabla 'remediaciones' en PostgreSQL (V004)

    //clave primaria autoincremental de 64 bits (bigserial en PostgreSQL)
    private Long id;

    //clave foranea al hallazgo que esta remediacion pretende mitigar o resolver
    private Long hallazgoId;

    //descripcion detallada del plan de accion o parche tecnico aplicado
    private String planAccion;

    //fecha limite objetivo acordada para aplicar la remediacion
    private LocalDate fechaLimite;

    //marca de tiempo del instante en que se aplico tecnicamente la solucion
    private OffsetDateTime aplicadaEn;

    //clave foranea al usuario (analista/admin) que ejecuto la remediacion
    private Long remediadoPor;

    //indica si un segundo tecnico o administrador ha verificado que el parche funciona
    private boolean verificado;

    //clave foranea al usuario verificador (doble control de seguridad)
    private Long verificadoPor;

    //marca de tiempo en la que se completo la verificacion cruzada
    private OffsetDateTime verificadoEn;

    //marcas temporales de auditoria
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Remediacion() {
    }

    /**
     * Crea una nueva instancia de dominio {@link Remediacion} pendiente de doble verificación cruzada
     * ({@code verificado = false}) para su inserción transaccional en PostgreSQL.
     *
     * @param hallazgoId   identificador del hallazgo asociado.
     * @param planAccion   descripción técnica del plan o medida de remediación.
     * @param fechaLimite  fecha límite objetivo acordada.
     * @param remediadoPor identificador del usuario técnico que registra o aplica la remediación.
     */
    public Remediacion(Long hallazgoId, String planAccion, LocalDate fechaLimite, Long remediadoPor) {
        this.hallazgoId = hallazgoId;
        this.planAccion = planAccion;
        this.fechaLimite = fechaLimite;
        this.remediadoPor = remediadoPor;
        this.verificado = false; //toda remediacion nace pendiente de verificacion cruzada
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

    public String getPlanAccion() {
        return planAccion;
    }

    public void setPlanAccion(String planAccion) {
        this.planAccion = planAccion;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public OffsetDateTime getAplicadaEn() {
        return aplicadaEn;
    }

    public void setAplicadaEn(OffsetDateTime aplicadaEn) {
        this.aplicadaEn = aplicadaEn;
    }

    public Long getRemediadoPor() {
        return remediadoPor;
    }

    public void setRemediadoPor(Long remediadoPor) {
        this.remediadoPor = remediadoPor;
    }

    public boolean isVerificado() {
        return verificado;
    }

    public void setVerificado(boolean verificado) {
        this.verificado = verificado;
    }

    public Long getVerificadoPor() {
        return verificadoPor;
    }

    public void setVerificadoPor(Long verificadoPor) {
        this.verificadoPor = verificadoPor;
    }

    public OffsetDateTime getVerificadoEn() {
        return verificadoEn;
    }

    public void setVerificadoEn(OffsetDateTime verificadoEn) {
        this.verificadoEn = verificadoEn;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(OffsetDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public OffsetDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(OffsetDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }

    @Override
    public String toString() {
        return "Remediacion{" +
                "id=" + id +
                ", hallazgoId=" + hallazgoId +
                ", fechaLimite=" + fechaLimite +
                ", aplicadaEn=" + aplicadaEn +
                ", remediadoPor=" + remediadoPor +
                ", verificado=" + verificado +
                ", verificadoPor=" + verificadoPor +
                ", verificadoEn=" + verificadoEn +
                ", creadoEn=" + creadoEn +
                ", actualizadoEn=" + actualizadoEn +
                '}';
    }
}
