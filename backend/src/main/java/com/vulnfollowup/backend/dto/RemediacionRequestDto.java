package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para registrar planes de remediacion o solicitar verificacion.
 * Representa el cuerpo JSON de entrada en POST /api/v1/remediaciones y opcionalmente en PATCH /{id}/verificar.
 */
public record RemediacionRequestDto(
        @NotNull(message = "El campo 'hallazgoId' es obligatorio")
        Long hallazgoId,

        @NotBlank(message = "El plan de accion es obligatorio")
        String planAccion,

        LocalDate fechaLimite,
        OffsetDateTime aplicadaEn,
        Long remediadoPor,

        //Campo opcional utilizado en operaciones de doble verificacion (PATCH /verificar)
        Long verificadoPor
) {
}
