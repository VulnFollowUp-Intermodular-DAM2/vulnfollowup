package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla 'activos' de la BBDD.
 *
 * En el enfoque JDBC con patron DAO (sin JPA/Hibernate):
 * - Esta clase actua unicamente como contenedor de datos en memoria (sin anotaciones @Entity).
 * - El DAO (ActivoDaoJdbcImpl) lee las filas de PostgreSQL con un ResultSet y rellena
 *   objetos de esta clase para enviarlos a los controladores REST y a las vistas.
 */
public class Activo {

    //1. Atributos que reflejan las columnas de la tabla 'activos' de PostgreSQL

    //clave primaria autoincremental de 64 bits (bigserial en PostgreSQL)
    private Long id;

    //nombre descriptivo del activo a proteger
    private String nombre;

    //codigo de inventario unico corporativo (ej. ACT-PAY-001)
    private String codigoInventario;

    //tipo de activo tecnologico (SERVIDOR, ESTACION_TRABAJO, DISPOSITIVO_RED, BASE_DATOS, APLICACION_WEB, etc.)
    private String tipoActivo;

    //direccion IP (tipo INET en PostgreSQL, gestionado como String en Java)
    private String direccionIp;

    //nombre de dominio completo (FQDN)
    private String fqdn;

    //ubicacion fisica (datacenter, sala SOC) o logica (cloud VPC, nodo)
    private String ubicacion;

    //criticidad del activo para la organizacion (BAJA, MEDIA, ALTA, CRITICA)
    private String criticidad;

    //clave foranea hacia usuarios (responsable tecnico asignado)
    private Long responsableId;

    //clave foranea hacia proveedores TIC (proveedor externo responsable)
    private Integer proveedorId;

    //clave foranea hacia contratos (acuerdo SLA asociado)
    private Integer contratoId;

    //estado del activo (activo o dado de baja)
    private boolean activo;

    //marcas de tiempo de auditoria
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Activo() {
    }

    //Constructor con parametros, para crear un nuevo activo en Java antes de insertarlo en PostgreSQL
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
        this.activo = true; //todos por defecto nacen activos
    }

    //Getters y setters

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
