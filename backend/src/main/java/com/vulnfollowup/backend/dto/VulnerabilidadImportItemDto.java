package com.vulnfollowup.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO inmutable de entrada que mapea cada registro de los JSON de vulnerabilidades
 * según el contrato en {@code snake_case} ({@code docs/api/json-import-format.md}).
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
