package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Hallazgo;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) de salida para la entidad Hallazgo.
 * Proporciona la informacion completa del hallazgo registrado, enriquecida con
 * identificadores y descripciones relevantes para la API REST.
 */
public class HallazgoResponseDto {

    private Long id;
    private Long activoId;
    private String activoNombre;
    private Long vulnerabilidadId;
    private String vulnerabilidadCve;
    private String estado;
    private String prioridad;
    private OffsetDateTime detectadoEn;
    private Long asignadoA;
    private LocalDate fechaLimite;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public HallazgoResponseDto() {
    }

    //Factoria para convertir una entidad de persistencia Hallazgo a su DTO de salida
    public static HallazgoResponseDto fromEntity(Hallazgo h) {
        if (h == null) {
            return null;
        }
        HallazgoResponseDto dto = new HallazgoResponseDto();
        dto.setId(h.getId());
        dto.setActivoId(h.getActivoId());
        dto.setVulnerabilidadId(h.getVulnerabilidadId());
        dto.setEstado(h.getEstado());
        dto.setPrioridad(h.getPrioridad());
        dto.setDetectadoEn(h.getDetectadoEn());
        dto.setAsignadoA(h.getAsignadoA());
        dto.setFechaLimite(h.getFechaLimite());
        dto.setCreadoEn(h.getCreadoEn());
        dto.setActualizadoEn(h.getActualizadoEn());
        return dto;
    }

    //Factoria que permite enriquecer el DTO con el nombre del activo y el CVE de la vulnerabilidad
    public static HallazgoResponseDto fromEntityEnriched(Hallazgo h, String activoNombre, String cveId) {
        HallazgoResponseDto dto = fromEntity(h);
        if (dto != null) {
            dto.setActivoNombre(activoNombre);
            dto.setVulnerabilidadCve(cveId);
        }
        return dto;
    }

    //Getters y setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getActivoId() {
        return activoId;
    }

    public void setActivoId(Long activoId) {
        this.activoId = activoId;
    }

    public String getActivoNombre() {
        return activoNombre;
    }

    public void setActivoNombre(String activoNombre) {
        this.activoNombre = activoNombre;
    }

    public Long getVulnerabilidadId() {
        return vulnerabilidadId;
    }

    public void setVulnerabilidadId(Long vulnerabilidadId) {
        this.vulnerabilidadId = vulnerabilidadId;
    }

    public String getVulnerabilidadCve() {
        return vulnerabilidadCve;
    }

    public void setVulnerabilidadCve(String vulnerabilidadCve) {
        this.vulnerabilidadCve = vulnerabilidadCve;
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

    public OffsetDateTime getDetectadoEn() {
        return detectadoEn;
    }

    public void setDetectadoEn(OffsetDateTime detectadoEn) {
        this.detectadoEn = detectadoEn;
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

