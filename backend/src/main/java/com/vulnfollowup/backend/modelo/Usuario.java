package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla 'usuarios' de la BBDD.
 *
 * En el enfoque JDBC con patrón DAO (sin JPA/Hibernate):
 * - Esta clase actúa únicamente como contenedor de datos en memoria (sin anotaciones @Entity).
 * - El DAO (UsuarioDaoJdbcImpl) lee las filas de PostgreSQL con un ResultSet y rellena
 *   objetos de esta clase para enviarlos al resto de la aplicación.
 */

public class Usuario {

    //1. Atributos que reflejan las columnas de la tabla 'usuarios' y su rol asociado

    //clave primaria (big serial en PostgreSQL)
    private Long id;

    private String nombreUsuario;
    private String email;
    private String passwordHash;
    private boolean activo;
    private String rol;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    //Constructor vacio, para rellanar con los metodos set cuandos e lee el resultado desde la BBDD
    public Usuario(){

    }

    //Constructor con parametros, cuando queramos crear un usuario nuevo en Java
    //antes de mandarlo a guardar en la BBDD mediante un insert
    public Usuario(String nombreUsuario, String email, String passwordHash, String rol){
        this.nombreUsuario = nombreUsuario;
        this.email = email;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.activo = true; //todos por defecto nacen activos

    }

    //Getters y setters


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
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
        return "Usuario{" +
            "id=" + id +
            ", nombreUsuario='" + nombreUsuario + '\'' +
            ", email='" + email + '\'' +
            ", activo=" + activo +
            ", rol='" + rol + '\'' +
            ", creadoEn=" + creadoEn +
            ", actualizadoEn=" + actualizadoEn +
            '}';
    }
    
}
