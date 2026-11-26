package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Proveedor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) para la entidad Proveedor TIC.
 * Utilizado para responder las peticiones de proveedores sin exponer detalles internos.
 */
public class ProveedorDto {

    private Integer id;

    @NotBlank(message = "El nombre del proveedor es obligatorio")
    @Size(max = 100, message = "El nombre del proveedor no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "El CIF/NIF del proveedor es obligatorio")
    @Size(max = 20, message = "El CIF/NIF no puede superar los 20 caracteres")
    private String cifNif;

    @Email(message = "El formato del correo electronico no es valido")
    @Size(max = 120, message = "El correo de contacto no puede superar los 120 caracteres")
    private String emailContacto;

    @Size(max = 25, message = "El telefono de contacto no puede superar los 25 caracteres")
    private String telefonoContacto;

    private String criticidad;
    private boolean activo = true;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public ProveedorDto() {
    }

    //Factoria para convertir una entidad de dominio Proveedor a su DTO correspondiente
    public static ProveedorDto fromEntity(Proveedor p) {
        if (p == null) {
            return null;
        }
        ProveedorDto dto = new ProveedorDto();
        dto.setId(p.getId());
        dto.setNombre(p.getNombre());
        dto.setCifNif(p.getCifNif());
        dto.setEmailContacto(p.getEmailContacto());
        dto.setTelefonoContacto(p.getTelefonoContacto());
        dto.setCriticidad(p.getCriticidad());
        dto.setActivo(p.isActivo());
        dto.setCreadoEn(p.getCreadoEn());
        dto.setActualizadoEn(p.getActualizadoEn());
        return dto;
    }

    //Transforma el DTO a la entidad de persistencia
    public Proveedor toEntity() {
        Proveedor p = new Proveedor();
        p.setId(this.id);
        p.setNombre(this.nombre);
        p.setCifNif(this.cifNif);
        p.setEmailContacto(this.emailContacto);
        p.setTelefonoContacto(this.telefonoContacto);
        p.setCriticidad(this.criticidad);
        p.setActivo(this.activo);
        p.setCreadoEn(this.creadoEn);
        p.setActualizadoEn(this.actualizadoEn);
        return p;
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
}

