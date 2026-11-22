package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) para registrar planes de remediacion o solicitar verificacion.
 * Representa el cuerpo JSON de entrada en POST /api/v1/remediaciones y opcionalmente en PATCH /{id}/verificar.
 */
public class RemediacionRequestDto {

    @NotNull(message = "El campo 'hallazgoId' es obligatorio")
    private Long hallazgoId;

    @NotBlank(message = "El plan de accion es obligatorio")
    private String planAccion;

    private LocalDate fechaLimite;

    private OffsetDateTime aplicadaEn;

    private Long remediadoPor;

    //Campo opcional utilizado en operaciones de doble verificacion (PATCH /verificar)
    private Long verificadoPor;

    public RemediacionRequestDto() {
    }

    public RemediacionRequestDto(Long hallazgoId, String planAccion, LocalDate fechaLimite,
                                 OffsetDateTime aplicadaEn, Long remediadoPor, Long verificadoPor) {
        this.hallazgoId = hallazgoId;
        this.planAccion = planAccion;
        this.fechaLimite = fechaLimite;
        this.aplicadaEn = aplicadaEn;
        this.remediadoPor = remediadoPor;
        this.verificadoPor = verificadoPor;
    }

    //Getters y setters

    public Long getHallazgoId() {
        return hallazgoId;
    }

    public void setHallazgoId(Long hallazgoId) {
        this.hallazgoId = hallazgoId;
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

    public Long getVerificadoPor() {
        return verificadoPor;
    }

    public void setVerificadoPor(Long verificadoPor) {
        this.verificadoPor = verificadoPor;
    }
}
