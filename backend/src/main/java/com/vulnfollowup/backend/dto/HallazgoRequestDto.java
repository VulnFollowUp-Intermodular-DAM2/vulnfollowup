package com.vulnfollowup.backend.dto;

import java.time.LocalDate;

/**
 * Objeto de Transferencia de Datos (DTO) para la creacion o actualizacion de un hallazgo.
 * Representa el cuerpo JSON de entrada para las peticiones POST /api/v1/hallazgos.
 */
public class HallazgoRequestDto {

    //Identificador obligatorio del activo afectado
    private Long activoId;

    //Identificador obligatorio de la vulnerabilidad detectada
    private Long vulnerabilidadId;

    //Estado opcional del ciclo de vida (por defecto 'ABIERTO' si no se envia)
    private String estado;

    //Prioridad opcional de remediacion (por defecto 'MEDIA' si no se envia)
    private String prioridad;

    //Identificador opcional del analista responsable asignado
    private Long asignadoA;

    //Fecha limite opcional para subsanar el hallazgo
    private LocalDate fechaLimite;

    public HallazgoRequestDto() {
    }

    public HallazgoRequestDto(Long activoId, Long vulnerabilidadId, String estado,
                              String prioridad, Long asignadoA, LocalDate fechaLimite) {
        this.activoId = activoId;
        this.vulnerabilidadId = vulnerabilidadId;
        this.estado = estado;
        this.prioridad = prioridad;
        this.asignadoA = asignadoA;
        this.fechaLimite = fechaLimite;
    }

    //Getters y setters

    public Long getActivoId() {
        return activoId;
    }

    public void setActivoId(Long activoId) {
        this.activoId = activoId;
    }

    public Long getVulnerabilidadId() {
        return vulnerabilidadId;
    }

    public void setVulnerabilidadId(Long vulnerabilidadId) {
        this.vulnerabilidadId = vulnerabilidadId;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public Long getAsignadoA() {
        return asignadoA;
    }

    public void setAsignadoA(Long asignadoA) {
        this.asignadoA = asignadoA;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
    }
}

