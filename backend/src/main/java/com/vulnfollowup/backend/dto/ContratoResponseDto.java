package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Contrato;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) de salida para contratos TIC y su clasificacion de riesgo DORA.
 */
public class ContratoResponseDto {

    private Integer id;
    private Integer proveedorId;
    private String proveedorNombre;
    private String codigoReferencia;
    private String descripcion;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private String nivelSla;
    private boolean activo;
    private String estadoDora;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public ContratoResponseDto() {
    }

    //Factoria basica entidad -> DTO
    public static ContratoResponseDto fromEntity(Contrato c) {
        if (c == null) {
            return null;
        }
        ContratoResponseDto dto = new ContratoResponseDto();
        dto.setId(c.getId());
        dto.setProveedorId(c.getProveedorId());
        dto.setCodigoReferencia(c.getCodigoReferencia());
        dto.setDescripcion(c.getDescripcion());
        dto.setFechaInicio(c.getFechaInicio());
        dto.setFechaFin(c.getFechaFin());
        dto.setNivelSla(c.getNivelSla());
        dto.setActivo(c.isActivo());
        dto.setCreadoEn(c.getCreadoEn());
        dto.setActualizadoEn(c.getActualizadoEn());
        return dto;
    }

    //Factoria enriquecida con el nombre del proveedor TIC y el estado de riesgo DORA calculado
    public static ContratoResponseDto fromEntityEnriched(Contrato c, String proveedorNombre, String estadoDora) {
        ContratoResponseDto dto = fromEntity(c);
        if (dto != null) {
            dto.setProveedorNombre(proveedorNombre);
            dto.setEstadoDora(estadoDora);
        }
        return dto;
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

    public String getProveedorNombre() {
        return proveedorNombre;
    }

    public void setProveedorNombre(String proveedorNombre) {
        this.proveedorNombre = proveedorNombre;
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

    public String getEstadoDora() {
        return estadoDora;
    }

    public void setEstadoDora(String estadoDora) {
        this.estadoDora = estadoDora;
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
