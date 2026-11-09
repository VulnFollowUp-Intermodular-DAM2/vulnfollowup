package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Modelo POJO que representa la entidad 'activos' en PostgreSQL.
 * Mapea los atributos de la tabla creada en V002__create_activos_proveedores_contratos.sql.
 */
public class Activo {

    private Long id;
    private String nombre;
    private String codigoInventario;
    private String tipoActivo;
    private String direccionIp;
    private String fqdn;
    private String ubicacion;
    private String criticidad;
    private Long responsableId;
    private Integer proveedorId;
    private Integer contratoId;
    private boolean activo;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public Activo() {
    }

    public Activo(String nombre, String codigoInventario, String tipoActivo, String direccionIp,
                  String fqdn, String ubicacion, String criticidad, Long responsableId,
                  Integer proveedorId, Integer contratoId) {
        this.nombre = nombre;
        this.codigoInventario = codigoInventario;
        this.tipoActivo = tipoActivo;
        this.direccionIp = direccionIp;
        this.fqdn = fqdn;
        this.ubicacion = ubicacion;
        this.criticidad = (criticidad != null && !criticidad.isBlank()) ? criticidad : "MEDIA";
        this.responsableId = responsableId;
        this.proveedorId = proveedorId;
        this.contratoId = contratoId;
        this.activo = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCodigoInventario() {
        return codigoInventario;
    }

    public void setCodigoInventario(String codigoInventario) {
        this.codigoInventario = codigoInventario;
    }

    public String getTipoActivo() {
        return tipoActivo;
    }

    public void setTipoActivo(String tipoActivo) {
        this.tipoActivo = tipoActivo;
    }

    public String getDireccionIp() {
        return direccionIp;
    }

    public void setDireccionIp(String direccionIp) {
        this.direccionIp = direccionIp;
    }

    public String getFqdn() {
        return fqdn;
    }

    public void setFqdn(String fqdn) {
        this.fqdn = fqdn;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }

    public String getCriticidad() {
        return criticidad;
    }

    public void setCriticidad(String criticidad) {
        this.criticidad = criticidad;
    }

    public Long getResponsableId() {
        return responsableId;
    }

    public void setResponsableId(Long responsableId) {
        this.responsableId = responsableId;
    }

    public Integer getProveedorId() {
        return proveedorId;
    }

    public void setProveedorId(Integer proveedorId) {
        this.proveedorId = proveedorId;
    }

    public Integer getContratoId() {
        return contratoId;
    }

    public void setContratoId(Integer contratoId) {
        this.contratoId = contratoId;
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
        return "Activo{" +
                "id=" + id +
                ", nombre='" + nombre + '\'' +
                ", codigoInventario='" + codigoInventario + '\'' +
                ", tipoActivo='" + tipoActivo + '\'' +
                ", direccionIp='" + direccionIp + '\'' +
                ", fqdn='" + fqdn + '\'' +
                ", ubicacion='" + ubicacion + '\'' +
                ", criticidad='" + criticidad + '\'' +
                ", responsableId=" + responsableId +
                ", proveedorId=" + proveedorId +
                ", contratoId=" + contratoId +
                ", activo=" + activo +
                ", creadoEn=" + creadoEn +
                ", actualizadoEn=" + actualizadoEn +
                '}';
    }
}
