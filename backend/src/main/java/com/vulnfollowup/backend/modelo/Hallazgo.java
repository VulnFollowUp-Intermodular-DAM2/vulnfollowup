package com.vulnfollowup.backend.modelo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla 'hallazgos' de la BBDD.
 *
 * En el enfoque JDBC con patron DAO (sin JPA/Hibernate):
 * - Esta clase actua unicamente como contenedor de datos en memoria (sin anotaciones @Entity).
 * - Representa la materializacion concreta de una vulnerabilidad en un activo determinado.
 * - El DAO (HallazgoDaoJdbcImpl) lee las filas de PostgreSQL con un ResultSet y rellena
 *   objetos de esta clase para la capa de servicio.
 */
public class Hallazgo {

    //1. Atributos que reflejan las columnas de la tabla 'hallazgos' en PostgreSQL

    //clave primaria autoincremental de 64 bits (bigserial en PostgreSQL)
    private Long id;

    //clave foranea al activo protegido en el que se ha detectado el hallazgo
    private Long activoId;

    //clave foranea a la vulnerabilidad detectada en el activo
    private Long vulnerabilidadId;

    //estado del ciclo de vida (ABIERTO, EN_REVISION, EN_REMEDIACION, RESUELTO, FALSO_POSITIVO, RIESGO_ACEPTADO)
    private String estado;

    //prioridad de atencion (BAJA, MEDIA, ALTA, URGENTE)
    private String prioridad;

    //marca de tiempo del momento exacto en el que se detecto la vulnerabilidad
    private OffsetDateTime detectadoEn;

    //clave foranea al usuario (analista/admin) responsable asignado
    private Long asignadoA;

    //fecha limite objetivo para resolver el hallazgo
    private LocalDate fechaLimite;

    //marcas temporales de auditoria
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Hallazgo() {
    }

    //Constructor con parametros, para registrar un nuevo hallazgo en Java antes de insertarlo en PostgreSQL
    public Hallazgo(Long activoId, Long vulnerabilidadId, String estado, String prioridad,
                    OffsetDateTime detectadoEn, Long asignadoA, LocalDate fechaLimite) {
        this.activoId = activoId;
        this.vulnerabilidadId = vulnerabilidadId;
        this.estado = (estado != null && !estado.isBlank()) ? estado : "ABIERTO";
        this.prioridad = (prioridad != null && !prioridad.isBlank()) ? prioridad : "MEDIA";
        this.detectadoEn = (detectadoEn != null) ? detectadoEn : OffsetDateTime.now();
        this.asignadoA = asignadoA;
        this.fechaLimite = fechaLimite;
    }

    //Getters y setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getActivoId() {
        return activoId;
    }

    public void setActivoId(Long activoId) {
        this.activoId = activoId;
    }

    public Long getVulnerabilidadId() {
        return vulnerabilidadId;
    }

    public void setVulnerabilidadId(Long vulnerabilidadId) {
        this.vulnerabilidadId = vulnerabilidadId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public OffsetDateTime getDetectadoEn() {
        return detectadoEn;
    }

    public void setDetectadoEn(OffsetDateTime detectadoEn) {
        this.detectadoEn = detectadoEn;
    }

    public Long getAsignadoA() {
        return asignadoA;
    }

    public void setAsignadoA(Long asignadoA) {
        this.asignadoA = asignadoA;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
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
        return "Hallazgo{" +
                "id=" + id +
                ", activoId=" + activoId +
                ", vulnerabilidadId=" + vulnerabilidadId +
                ", estado='" + estado + '\'' +
                ", prioridad='" + prioridad + '\'' +
                ", detectadoEn=" + detectadoEn +
                ", asignadoA=" + asignadoA +
                ", fechaLimite=" + fechaLimite +
                ", creadoEn=" + creadoEn +
                ", actualizadoEn=" + actualizadoEn +
                '}';
    }
}

