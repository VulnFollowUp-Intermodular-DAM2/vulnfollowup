package com.vulnfollowup.backend.dto;

import java.time.LocalDate;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable para la creacion o actualizacion de un hallazgo.
 * Representa el cuerpo JSON de entrada para POST /api/v1/hallazgos y PATCH /api/v1/hallazgos/{id}/estado.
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
