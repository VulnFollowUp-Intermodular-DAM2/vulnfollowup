package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Activo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) para la entidad Activo.
 * Desacopla la representacion expuesta en la API REST del modelo de base de datos.
 */
public class ActivoDto {

    private Long id;

    @NotBlank(message = "El nombre del activo es obligatorio")
    @Size(max = 100, message = "El nombre del activo no puede superar los 100 caracteres")
    private String nombre;

    @Size(max = 50, message = "El codigo de inventario no puede superar los 50 caracteres")
    private String codigoInventario;

    @NotBlank(message = "El tipo de activo es obligatorio")
    @Size(max = 30, message = "El tipo de activo no puede superar los 30 caracteres")
    private String tipoActivo;

    private String direccionIp;

    @Size(max = 255, message = "El FQDN no puede superar los 255 caracteres")
    private String fqdn;

    @Size(max = 100, message = "La ubicacion no puede superar los 100 caracteres")
    private String ubicacion;

    private String criticidad;
    private Long responsableId;
    private Integer proveedorId;
    private Integer contratoId;
    private boolean activo = true;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public ActivoDto() {
    }

    //Metodo factoria para convertir una entidad de dominio Activo a su DTO de salida
    public static ActivoDto fromEntity(Activo activo) {
        if (activo == null) {
            return null;
        }
        ActivoDto dto = new ActivoDto();
        dto.setId(activo.getId());
        dto.setNombre(activo.getNombre());
        dto.setCodigoInventario(activo.getCodigoInventario());
        dto.setTipoActivo(activo.getTipoActivo());
        dto.setDireccionIp(activo.getDireccionIp());
        dto.setFqdn(activo.getFqdn());
        dto.setUbicacion(activo.getUbicacion());
        dto.setCriticidad(activo.getCriticidad());
        dto.setResponsableId(activo.getResponsableId());
        dto.setProveedorId(activo.getProveedorId());
        dto.setContratoId(activo.getContratoId());
        dto.setActivo(activo.isActivo());
        dto.setCreadoEn(activo.getCreadoEn());
        dto.setActualizadoEn(activo.getActualizadoEn());
        return dto;
    }

    //Metodo para transformar el DTO a entidad de dominio
    public Activo toEntity() {
        Activo a = new Activo();
        a.setId(this.id);
        a.setNombre(this.nombre);
        a.setCodigoInventario(this.codigoInventario);
        a.setTipoActivo(this.tipoActivo);
        a.setDireccionIp(this.direccionIp);
        a.setFqdn(this.fqdn);
        a.setUbicacion(this.ubicacion);
        a.setCriticidad(this.criticidad);
        a.setResponsableId(this.responsableId);
        a.setProveedorId(this.proveedorId);
        a.setContratoId(this.contratoId);
        a.setActivo(this.activo);
        a.setCreadoEn(this.creadoEn);
        a.setActualizadoEn(this.actualizadoEn);
        return a;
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
}

