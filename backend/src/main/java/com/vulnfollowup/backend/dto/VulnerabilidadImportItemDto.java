package com.vulnfollowup.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO inmutable de entrada que mapea cada registro de los ficheros JSON de vulnerabilidades
 * según el contrato en {@code snake_case} ({@code docs/api/json-import-format.md}).
 *
 * @param cveId          identificador CVE de la vulnerabilidad ({@code cve_id}).
 * @param titulo         título descriptivo breve de la vulnerabilidad ({@code titulo}).
 * @param descripcion    descripción técnica del fallo ({@code descripcion}).
 * @param versionCvss    versión del estándar CVSS declarada en el JSON ({@code version_cvss}).
 * @param vectorCvss     vector completo CVSS del registro importado ({@code vector_cvss}).
 * @param puntuacionCvss puntuación numérica CVSS ({@code puntuacion_cvss}).
 * @param severidad      nivel de severidad ({@code severidad}).
 * @param publicadaEn    fecha de publicación en formato texto ISO ({@code publicada_en}).
 */
public record VulnerabilidadImportItemDto(@JsonProperty("cve_id") String cveId,
                                          @JsonProperty("titulo") String titulo,
                                          @JsonProperty("descripcion") String descripcion,
                                          @JsonProperty("version_cvss") String versionCvss,
                                          @JsonProperty("vector_cvss") String vectorCvss,
                                          @JsonProperty("puntuacion_cvss") Double puntuacionCvss,
                                          @JsonProperty("severidad") String severidad,
                                          @JsonProperty("publicada_en") String publicadaEn

) {
}
