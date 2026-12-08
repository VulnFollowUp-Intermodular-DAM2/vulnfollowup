package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para crear o actualizar contratos TIC ({@code /api/v1/contratos}).
 * Aplica validaciones Jakarta básicas antes de pasar a la capa de servicio.
 *
 * @param proveedorId      identificador obligatorio del proveedor TIC titular del contrato.
 * @param codigoReferencia código único de referencia contractual (máximo 50 caracteres).
 * @param descripcion      descripción opcional del objeto o alcance del contrato (máximo 255 caracteres).
 * @param fechaInicio      fecha obligatoria de entrada en vigor del contrato.
 * @param fechaFin         fecha opcional de finalización o vencimiento (debe ser posterior o igual a {@code fechaInicio}).
 * @param nivelSla         acuerdo de nivel de servicio (SLA) comprometido (máximo 50 caracteres).
 * @param activo           indica si el contrato queda activo tras su creación o actualización.
 */
public record ContratoRequestDto(
        @NotNull(message = "El campo 'proveedorId' es obligatorio")
        Integer proveedorId,

        @NotBlank(message = "El codigo de referencia del contrato es obligatorio")
        @Size(max = 50, message = "El codigo de referencia no puede superar los 50 caracteres")
        String codigoReferencia,

        @Size(max = 255, message = "La descripcion no puede superar los 255 caracteres")
        String descripcion,

        @NotNull(message = "La fecha de inicio del contrato es obligatoria")
        LocalDate fechaInicio,

        LocalDate fechaFin,

        @Size(max = 50, message = "El nivel de SLA no puede superar los 50 caracteres")
        String nivelSla,

        Boolean activo
) {
}
