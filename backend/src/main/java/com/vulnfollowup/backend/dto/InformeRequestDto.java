package com.vulnfollowup.backend.dto;

/**
 * DTO inmutable de entrada para solicitar la generación asíncrona de un informe ejecutivo (PDF o CSV).
 * Todos los campos son opcionales; si no se especifica {@code formato}, se genera en PDF por defecto.
 *
 * @param formato        formato de salida solicitado ({@code PDF} o {@code CSV}).
 * @param estadoHallazgo filtro opcional por estado del hallazgo ({@code ABIERTO}, {@code EN_REVISION}, etc.).
 * @param severidad      filtro opcional por severidad de la vulnerabilidad ({@code CRITICA}, {@code ALTA}, etc.).
 * @param titulo         título personalizado opcional para la cabecera del informe.
 */
public record InformeRequestDto(
        String formato,
        String estadoHallazgo,
        String severidad,
        String titulo
) {
}
