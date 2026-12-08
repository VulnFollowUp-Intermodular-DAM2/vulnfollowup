package com.vulnfollowup.backend.dto;

import java.time.LocalDate;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la creación o actualización de un hallazgo.
 * Representa el cuerpo JSON de entrada para {@code POST /api/v1/hallazgos} y {@code PATCH /api/v1/hallazgos/{id}/estado}.
 *
 * @param activoId         identificador obligatorio del activo afectado en alta ({@code POST}).
 * @param vulnerabilidadId identificador obligatorio de la vulnerabilidad detectada en alta ({@code POST}).
 * @param estado           estado opcional del ciclo de vida (por defecto {@code ABIERTO} si se omite en alta).
 * @param prioridad        prioridad opcional de remediación (por defecto {@code MEDIA} si se omite en alta).
 * @param asignadoA        identificador opcional del analista responsable asignado.
 * @param fechaLimite      fecha límite opcional para subsanar el hallazgo.
 */
public record HallazgoRequestDto(
        //Identificador obligatorio del activo afectado en alta (POST)
        Long activoId,

        //Identificador obligatorio de la vulnerabilidad detectada en alta (POST)
        Long vulnerabilidadId,

        //Estado opcional del ciclo de vida (por defecto 'ABIERTO' si no se envia en alta)
        String estado,

        //Prioridad opcional de remediacion (por defecto 'MEDIA' si no se envia en alta)
        String prioridad,

        //Identificador opcional del analista responsable asignado
        Long asignadoA,

        //Fecha limite opcional para subsanar el hallazgo
        LocalDate fechaLimite
) {
}
