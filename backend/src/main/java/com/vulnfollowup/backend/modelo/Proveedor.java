package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Modelo POJO que representa la entidad 'proveedores' en PostgreSQL.
 * Mapea los atributos de la tabla creada en V002__create_activos_proveedores_contratos.sql.
 */
public class Proveedor {

    private Integer id;
    private String nombre;
    private String cifNif;
    private String emailContacto;
    private String telefonoContacto;
    private String criticidad;
    private boolean activo;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public Proveedor() {
    }

    public Proveedor(String nombre, String cifNif, String emailContacto, String telefonoContacto, String criticidad) {
        this.nombre = nombre;
        this.cifNif = cifNif;
        this.emailContacto = emailContacto;
        this.telefonoContacto = telefonoContacto;
        this.criticidad = (criticidad != null && !criticidad.isBlank()) ? criticidad : "MEDIA";
        this.activo = true;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCifNif() {
        return cifNif;
    }

    public void setCifNif(String cifNif) {
        this.cifNif = cifNif;
    }

    public String getEmailContacto() {
        return emailContacto;
    }

    public void setEmailContacto(String emailContacto) {
        this.emailContacto = emailContacto;
    }

    public String getTelefonoContacto() {
        return telefonoContacto;
    }

    public void setTelefonoContacto(String telefonoContacto) {
        this.telefonoContacto = telefonoContacto;
    }

    public String getCriticidad() {
        return criticidad;
    }

    public void setCriticidad(String criticidad) {
        this.criticidad = criticidad;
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
        return "Proveedor{" +
                "id=" + id +
                ", nombre='" + nombre + '\'' +
                ", cifNif='" + cifNif + '\'' +
                ", emailContacto='" + emailContacto + '\'' +
                ", telefonoContacto='" + telefonoContacto + '\'' +
                ", criticidad='" + criticidad + '\'' +
                ", activo=" + activo +
                ", creadoEn=" + creadoEn +
                ", actualizadoEn=" + actualizadoEn +
                '}';
    }
}
