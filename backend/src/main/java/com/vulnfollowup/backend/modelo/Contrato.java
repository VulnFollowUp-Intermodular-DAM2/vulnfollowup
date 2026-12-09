package com.vulnfollowup.backend.modelo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla {@code contratos} de PostgreSQL.
 *
 * En el enfoque JDBC con patrón DAO (sin JPA/Hibernate) y Capas Cerradas:
 * <ul>
 *   <li>Actúa únicamente como contenedor interno de datos en memoria (sin anotaciones {@code @Entity}).</li>
 *   <li>Modela los contratos de soporte, SLA y fechas de vigencia DORA vinculados a proveedores TIC.</li>
 * </ul>
 */
public class Contrato {

    //1. Atributos que reflejan las columnas de la tabla 'contratos' en PostgreSQL

    //clave primaria autoincremental de 32 bits (serial en PostgreSQL)
    private Integer id;

    //clave foranea obligatoria hacia el proveedor TIC titular del contrato
    private Integer proveedorId;

    //codigo contractual unico corporativo (ej. CTR-2025-HOST-001)
    private String codigoReferencia;

    //descripcion del alcance del servicio contratado
    private String descripcion;

    //fecha de entrada en vigor del contrato
    private LocalDate fechaInicio;

    //fecha limite o de revision anual (opcional; clave para alertas de vencimiento DORA)
    private LocalDate fechaFin;

    //acuerdo de nivel de servicio pactado (ej. 24x7 99.95%)
    private String nivelSla;

    //indica si el contrato esta habilitado en el sistema
    private boolean activo;

    //marcas temporales de auditoria gestionadas por PostgreSQL
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Contrato() {
    }

    /**
     * Crea una nueva instancia de dominio {@link Contrato} habilitada por defecto ({@code activo = true})
     * para su inserción en base de datos.
     *
     * @param proveedorId      identificador del proveedor TIC titular del contrato.
     * @param codigoReferencia código único de referencia contractual.
     * @param descripcion      descripción del alcance del servicio contratado.
     * @param fechaInicio      fecha de entrada en vigor del contrato.
     * @param fechaFin         fecha prevista de vencimiento o revisión DORA.
     * @param nivelSla         acuerdo de nivel de servicio (SLA) pactado.
     */
    public Contrato(Integer proveedorId, String codigoReferencia, String descripcion,
                    LocalDate fechaInicio, LocalDate fechaFin, String nivelSla) {
        this.proveedorId = proveedorId;
        this.codigoReferencia = codigoReferencia;
        this.descripcion = descripcion;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.nivelSla = nivelSla;
        this.activo = true; //todos por defecto nacen activos
    }

    //Getters y setters

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getProveedorId() {
        return proveedorId;
    }

    public void setProveedorId(Integer proveedorId) {
        this.proveedorId = proveedorId;
    }

    public String getCodigoReferencia() {
        return codigoReferencia;
    }

    public void setCodigoReferencia(String codigoReferencia) {
        this.codigoReferencia = codigoReferencia;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public String getNivelSla() {
        return nivelSla;
    }

    public void setNivelSla(String nivelSla) {
        this.nivelSla = nivelSla;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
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
        return "Contrato{" +
                "id=" + id +
                ", proveedorId=" + proveedorId +
                ", codigoReferencia='" + codigoReferencia + '\'' +
                ", fechaInicio=" + fechaInicio +
                ", fechaFin=" + fechaFin +
                ", nivelSla='" + nivelSla + '\'' +
                ", activo=" + activo +
                ", creadoEn=" + creadoEn +
                ", actualizadoEn=" + actualizadoEn +
                '}';
    }
}
