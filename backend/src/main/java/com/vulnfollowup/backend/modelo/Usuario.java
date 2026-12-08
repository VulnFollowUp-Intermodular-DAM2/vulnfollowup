package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla {@code usuarios} y su rol RBAC en PostgreSQL.
 *
 * En el enfoque JDBC con patrón DAO (sin JPA/Hibernate) y Capas Cerradas:
 * <ul>
 *   <li>Actúa únicamente como contenedor interno de datos en memoria (sin anotaciones {@code @Entity}).</li>
 *   <li>Es utilizado exclusivamente en la capa interna por {@code UsuarioDaoJdbcImpl}, {@code UsuarioService}
 *       y {@code CustomUserDetailsService}, sin exponer {@code passwordHash} fuera del backend.</li>
 * </ul>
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

    //Constructor vacío para rellenar con los métodos set cuando se lee el resultado desde PostgreSQL
    public Usuario(){

    }

    /**
     * Crea una nueva instancia de dominio {@link Usuario} habilitada por defecto ({@code activo = true})
     * para su persistencia interna en PostgreSQL.
     *
     * @param nombreUsuario nombre público de usuario en la plataforma.
     * @param email         dirección de correo electrónico usada como identificador de acceso.
     * @param passwordHash  resumen BCrypt de la contraseña del usuario.
     * @param rol           rol RBAC asignado ({@code ADMIN}, {@code ANALYST} o {@code VIEWER}).
     */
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
