package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla 'proveedores' de la BBDD.
 *
 * En el enfoque JDBC con patron DAO (sin JPA/Hibernate):
 * - Esta clase actua unicamente como contenedor de datos en memoria (sin anotaciones @Entity).
 * - El DAO (ProveedorDaoJdbcImpl) lee las filas de PostgreSQL con un ResultSet y rellena
 *   objetos de esta clase para enviarlos al resto de la aplicacion (controladores REST).
 */
public class Proveedor {

    //1. Atributos que reflejan las columnas de la tabla 'proveedores' en PostgreSQL

    //clave primaria autoincremental (serial en PostgreSQL)
    private Integer id;

    //nombre comercial o razon social del proveedor TIC (unico en BBDD)
    private String nombre;

    //identificador fiscal unico (CIF / NIF)
    private String cifNif;

    //correo electronico de contacto para soporte o notificaciones
    private String emailContacto;

    //telefono de contacto directo
    private String telefonoContacto;

    //nivel de criticidad segun clasificacion SGE / DORA (BAJA, MEDIA, ALTA, CRITICA)
    private String criticidad;

    //indica si el proveedor sigue activo en la organizacion
    private boolean activo;

    //marcas de tiempo de auditoria
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Proveedor() {
    }

    //Constructor con parametros, cuando queramos crear un proveedor nuevo en Java
    //antes de mandarlo a guardar en la BBDD mediante un insert
    public Proveedor(String nombre, String cifNif, String emailContacto, String telefonoContacto, String criticidad) {
        this.nombre = nombre;
        this.cifNif = cifNif;
        this.emailContacto = emailContacto;
        this.telefonoContacto = telefonoContacto;
        this.criticidad = (criticidad != null && !criticidad.isBlank()) ? criticidad : "MEDIA";
        this.activo = true; //todos por defecto nacen activos
    }

    //Getters y setters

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
