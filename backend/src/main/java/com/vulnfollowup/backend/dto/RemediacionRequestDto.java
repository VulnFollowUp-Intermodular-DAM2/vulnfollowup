package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para registrar planes de remediación o solicitar verificación.
 * Representa el cuerpo JSON de entrada en {@code POST /api/v1/remediaciones} y opcionalmente en {@code PATCH /{id}/verificar}.
 *
 * @param hallazgoId    identificador obligatorio del hallazgo sobre el que se registra el plan de acción.
 * @param planAccion    descripción técnica obligatoria de las medidas de remediación a ejecutar.
 * @param fechaLimite   fecha límite opcional prevista para completar la remediación.
 * @param aplicadaEn    marca temporal UTC opcional indicando cuándo se aplicó la medida técnica.
 * @param remediadoPor  identificador de respaldo del técnico ejecutor usado solo fuera de contexto HTTP autenticado.
 * @param verificadoPor identificador de respaldo empleado opcionalmente en operaciones de doble verificación ({@code PATCH /verificar}).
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
