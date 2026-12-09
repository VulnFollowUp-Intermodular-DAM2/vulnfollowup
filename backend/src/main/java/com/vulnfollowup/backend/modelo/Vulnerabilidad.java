package com.vulnfollowup.backend.modelo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla {@code vulnerabilidades} de PostgreSQL.
 *
 * En el enfoque JDBC con patrón DAO (sin JPA/Hibernate) y Capas Cerradas:
 * <ul>
 *   <li>Actúa únicamente como contenedor interno de datos en memoria (sin anotaciones {@code @Entity}).</li>
 *   <li>El DAO ({@code VulnerabilidadDaoJdbcImpl}) mapea las filas de {@code ResultSet} para que
 *       {@code VulnerabilidadService} las valide y las transforme en {@code VulnerabilidadDto}.</li>
 * </ul>
 */
public class Vulnerabilidad {

    //1. Atributos que reflejan las columnas de la tabla 'vulnerabilidades' en PostgreSQL

    //clave primaria autoincremental de 64 bits (bigserial en PostgreSQL)
    private Long id;

    //identificador estandarizado CVE (ej. CVE-2024-3094, VFU-0012)
    private String cveId;

    //titulo descriptivo y sintetico de la vulnerabilidad
    private String titulo;

    //descripcion detallada del impacto tecnico y vectores de ataque
    private String descripcion;

    //vector de ataque CVSS v3.1 (ej. CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H)
    private String vectorCvss;

    //puntuacion base CVSS (rango 0.0 a 10.0 con un decimal)
    private Double puntuacionCvss;

    //nivel de severidad (INFORMATIVA, BAJA, MEDIA, ALTA, CRITICA)
    private String severidad;

    //fecha en la que fue publicada oficialmente la vulnerabilidad
    private LocalDate publicadaEn;

    //marcas temporales de auditoria gestionadas por PostgreSQL
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Vulnerabilidad() {
    }

    /**
     * Crea una nueva instancia de dominio {@link Vulnerabilidad} lista para insertarse en el catálogo.
     *
     * @param cveId          código identificador estandarizado CVE.
     * @param titulo         título descriptivo breve de la vulnerabilidad.
     * @param descripcion    descripción técnica detallada de impacto y vectores.
     * @param vectorCvss     cadena vectorial CVSS asociada.
     * @param puntuacionCvss puntuación numérica base CVSS en el rango {@code [0.0, 10.0]}.
     * @param severidad      nivel de severidad normalizado ({@code INFORMATIVA} a {@code CRITICA}).
     * @param publicadaEn    fecha oficial de publicación de la vulnerabilidad.
     */
    public Vulnerabilidad(String cveId, String titulo, String descripcion, String vectorCvss,
                          Double puntuacionCvss, String severidad, LocalDate publicadaEn) {
        this.cveId = cveId;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.vectorCvss = vectorCvss;
        this.puntuacionCvss = puntuacionCvss;
        this.severidad = severidad;
        this.publicadaEn = publicadaEn;
    }

    //Getters y setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCveId() {
        return cveId;
    }

    public void setCveId(String cveId) {
        this.cveId = cveId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getVectorCvss() {
        return vectorCvss;
    }

    public void setVectorCvss(String vectorCvss) {
        this.vectorCvss = vectorCvss;
    }

    public Double getPuntuacionCvss() {
        return puntuacionCvss;
    }

    public void setPuntuacionCvss(Double puntuacionCvss) {
        this.puntuacionCvss = puntuacionCvss;
    }

    public String getSeveridad() {
        return severidad;
    }

    public void setSeveridad(String severidad) {
        this.severidad = severidad;
    }

    public LocalDate getPublicadaEn() {
        return publicadaEn;
    }

    public void setPublicadaEn(LocalDate publicadaEn) {
        this.publicadaEn = publicadaEn;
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
        return "Vulnerabilidad{" +
                "id=" + id +
                ", cveId='" + cveId + '\'' +
                ", titulo='" + titulo + '\'' +
                ", vectorCvss='" + vectorCvss + '\'' +
                ", puntuacionCvss=" + puntuacionCvss +
                ", severidad='" + severidad + '\'' +
                ", publicadaEn=" + publicadaEn +
                ", creadoEn=" + creadoEn +
                ", actualizadoEn=" + actualizadoEn +
                '}';
    }
}

