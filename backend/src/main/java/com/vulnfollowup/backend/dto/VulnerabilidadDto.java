package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Vulnerabilidad;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) para la entidad Vulnerabilidad.
 * Utilizado tanto para recibir nuevas vulnerabilidades (POST) como para responder consultas (GET).
 */
public class VulnerabilidadDto {

    private Long id;
    private String cveId;
    private String titulo;
    private String descripcion;
    private String vectorCvss;
    private Double puntuacionCvss;
    private String severidad;
    private LocalDate publicadaEn;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public VulnerabilidadDto() {
    }

    //Factoria para mapear una entidad de persistencia Vulnerabilidad a su DTO
    public static VulnerabilidadDto fromEntity(Vulnerabilidad v) {
        if (v == null) {
            return null;
        }
        VulnerabilidadDto dto = new VulnerabilidadDto();
        dto.setId(v.getId());
        dto.setCveId(v.getCveId());
        dto.setTitulo(v.getTitulo());
        dto.setDescripcion(v.getDescripcion());
        dto.setVectorCvss(v.getVectorCvss());
        dto.setPuntuacionCvss(v.getPuntuacionCvss());
        dto.setSeveridad(v.getSeveridad());
        dto.setPublicadaEn(v.getPublicadaEn());
        dto.setCreadoEn(v.getCreadoEn());
        dto.setActualizadoEn(v.getActualizadoEn());
        return dto;
    }

    //Convierte el DTO a la entidad de persistencia Vulnerabilidad
    public Vulnerabilidad toEntity() {
        Vulnerabilidad v = new Vulnerabilidad();
        v.setId(this.id);
        v.setCveId(this.cveId);
        v.setTitulo(this.titulo);
        v.setDescripcion(this.descripcion);
        v.setVectorCvss(this.vectorCvss);
        v.setPuntuacionCvss(this.puntuacionCvss);
        v.setSeveridad(this.severidad);
        v.setPublicadaEn(this.publicadaEn);
        v.setCreadoEn(this.creadoEn);
        v.setActualizadoEn(this.actualizadoEn);
        return v;
    }

    //Getters y setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCveId() {
        return cveId;
    }

    public void setCveId(String cveId) {
        this.cveId = cveId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getVectorCvss() {
        return vectorCvss;
    }

    public void setVectorCvss(String vectorCvss) {
        this.vectorCvss = vectorCvss;
    }

    public Double getPuntuacionCvss() {
        return puntuacionCvss;
    }

    public void setPuntuacionCvss(Double puntuacionCvss) {
        this.puntuacionCvss = puntuacionCvss;
    }

    public String getSeveridad() {
        return severidad;
    }

    public void setSeveridad(String severidad) {
        this.severidad = severidad;
    }

    public LocalDate getPublicadaEn() {
        return publicadaEn;
    }

    public void setPublicadaEn(LocalDate publicadaEn) {
        this.publicadaEn = publicadaEn;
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

