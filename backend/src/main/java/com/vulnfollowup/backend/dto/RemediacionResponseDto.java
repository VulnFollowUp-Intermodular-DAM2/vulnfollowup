package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Remediacion;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) de salida para la entidad Remediacion.
 * Expone los detalles del plan de accion, fechas y estado de doble verificacion enriquecidos con nombres legibles.
 */
public class RemediacionResponseDto {

    private Long id;
    private Long hallazgoId;
    private String hallazgoEstado;
    private String planAccion;
    private LocalDate fechaLimite;
    private OffsetDateTime aplicadaEn;
    private Long remediadoPor;
    private String remediadoPorNombre;
    private boolean verificado;
    private Long verificadoPor;
    private String verificadoPorNombre;
    private OffsetDateTime verificadoEn;
    private OffsetDateTime creadoEn;
    private OffsetDateTime actualizadoEn;

    public RemediacionResponseDto() {
    }

    //Factoria para mapear una entidad Remediacion a su DTO de salida basico
    public static RemediacionResponseDto fromEntity(Remediacion r) {
        if (r == null) {
            return null;
        }
        RemediacionResponseDto dto = new RemediacionResponseDto();
        dto.setId(r.getId());
        dto.setHallazgoId(r.getHallazgoId());
        dto.setPlanAccion(r.getPlanAccion());
        dto.setFechaLimite(r.getFechaLimite());
        dto.setAplicadaEn(r.getAplicadaEn());
        dto.setRemediadoPor(r.getRemediadoPor());
        dto.setVerificado(r.isVerificado());
        dto.setVerificadoPor(r.getVerificadoPor());
        dto.setVerificadoEn(r.getVerificadoEn());
        dto.setCreadoEn(r.getCreadoEn());
        dto.setActualizadoEn(r.getActualizadoEn());
        return dto;
    }

    //Factoria enriquecida con el estado actual del hallazgo y los nombres de usuario del tecnico y verificador
    public static RemediacionResponseDto fromEntityEnriched(Remediacion r, String hallazgoEstado,
                                                              String remediadoPorNombre, String verificadoPorNombre) {
        RemediacionResponseDto dto = fromEntity(r);
        if (dto != null) {
            dto.setHallazgoEstado(hallazgoEstado);
            dto.setRemediadoPorNombre(remediadoPorNombre);
            dto.setVerificadoPorNombre(verificadoPorNombre);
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

    public Long getHallazgoId() {
        return hallazgoId;
    }

    public void setHallazgoId(Long hallazgoId) {
        this.hallazgoId = hallazgoId;
    }

    public String getHallazgoEstado() {
        return hallazgoEstado;
    }

    public void setHallazgoEstado(String hallazgoEstado) {
        this.hallazgoEstado = hallazgoEstado;
    }

    public String getPlanAccion() {
        return planAccion;
    }

    public void setPlanAccion(String planAccion) {
        this.planAccion = planAccion;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public void setFechaLimite(LocalDate fechaLimite) {
        this.fechaLimite = fechaLimite;
    }

    public OffsetDateTime getAplicadaEn() {
        return aplicadaEn;
    }

    public void setAplicadaEn(OffsetDateTime aplicadaEn) {
        this.aplicadaEn = aplicadaEn;
    }

    public Long getRemediadoPor() {
        return remediadoPor;
    }

    public void setRemediadoPor(Long remediadoPor) {
        this.remediadoPor = remediadoPor;
    }

    public String getRemediadoPorNombre() {
        return remediadoPorNombre;
    }

    public void setRemediadoPorNombre(String remediadoPorNombre) {
        this.remediadoPorNombre = remediadoPorNombre;
    }

    public boolean isVerificado() {
        return verificado;
    }

    public void setVerificado(boolean verificado) {
        this.verificado = verificado;
    }

    public Long getVerificadoPor() {
        return verificadoPor;
    }

    public void setVerificadoPor(Long verificadoPor) {
        this.verificadoPor = verificadoPor;
    }

    public String getVerificadoPorNombre() {
        return verificadoPorNombre;
    }

    public void setVerificadoPorNombre(String verificadoPorNombre) {
        this.verificadoPorNombre = verificadoPorNombre;
    }

    public OffsetDateTime getVerificadoEn() {
        return verificadoEn;
    }

    public void setVerificadoEn(OffsetDateTime verificadoEn) {
        this.verificadoEn = verificadoEn;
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
