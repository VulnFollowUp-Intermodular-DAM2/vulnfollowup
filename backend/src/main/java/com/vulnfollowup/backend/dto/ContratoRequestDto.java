package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para crear o actualizar contratos TIC (/api/v1/contratos).
 * Aplica validaciones Jakarta basicas antes de pasar a la capa de servicio.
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
