package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Objeto de Transferencia de Datos (DTO) para crear o actualizar contratos TIC (/api/v1/contratos).
 * Aplica validaciones Jakarta basicas antes de pasar a la capa de servicio.
 */
public class ContratoRequestDto {

    @NotNull(message = "El campo 'proveedorId' es obligatorio")
    private Integer proveedorId;

    @NotBlank(message = "El codigo de referencia del contrato es obligatorio")
    @Size(max = 50, message = "El codigo de referencia no puede superar los 50 caracteres")
    private String codigoReferencia;

    @Size(max = 255, message = "La descripcion no puede superar los 255 caracteres")
    private String descripcion;

    @NotNull(message = "La fecha de inicio del contrato es obligatoria")
    private LocalDate fechaInicio;

    private LocalDate fechaFin;

    @Size(max = 50, message = "El nivel de SLA no puede superar los 50 caracteres")
    private String nivelSla;

    private Boolean activo;

    public ContratoRequestDto() {
    }

    public ContratoRequestDto(Integer proveedorId, String codigoReferencia, String descripcion,
                              LocalDate fechaInicio, LocalDate fechaFin, String nivelSla, Boolean activo) {
        this.proveedorId = proveedorId;
        this.codigoReferencia = codigoReferencia;
        this.descripcion = descripcion;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.nivelSla = nivelSla;
        this.activo = activo;
    }

    //Getters y setters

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

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}
