package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Objeto de Transferencia de Datos (DTO) inmutable de entrada para registrar evidencias mediante JSON.
 * Permite calcular la huella SHA-256 real sobre contenido Base64, texto UTF-8 o metadatos del archivo.
 *
 * @param hallazgoId         identificador obligatorio del hallazgo al que se vincula la evidencia.
 * @param remediacionId      identificador opcional de la remediación asociada al hallazgo.
 * @param nombreFichero      nombre original del fichero de evidencia (se sanea en servidor contra Path Traversal).
 * @param tipoMime           tipo MIME obligatorio del archivo adjunto (máximo 100 caracteres).
 * @param rutaAlmacenamiento ruta lógica opcional de almacenamiento (máximo 500 caracteres, sin secuencias {@code ..}).
 * @param tamanoBytes        tamaño declarado en bytes cuando no se envía contenido Base64 ni texto plano.
 * @param contenidoBase64    contenido binario codificado en Base64 para el cálculo exacto de SHA-256 en el servidor.
 * @param contenidoTexto     alternativa en texto plano UTF-8 para pruebas REST rápidas sin multipart.
 * @param subidoPor          identificador de respaldo empleado únicamente fuera de contexto HTTP autenticado.
 */
public record EvidenciaRequestDto(
        @NotNull(message = "El campo 'hallazgoId' es obligatorio")
        Long hallazgoId,

        Long remediacionId,

        @NotBlank(message = "El nombre del fichero es obligatorio")
        @Size(max = 255, message = "El nombre del fichero no puede superar los 255 caracteres")
        String nombreFichero,

        @NotBlank(message = "El tipo MIME es obligatorio")
        @Size(max = 100, message = "El tipo MIME no puede superar los 100 caracteres")
        String tipoMime,

        @Size(max = 500, message = "La ruta de almacenamiento no puede superar los 500 caracteres")
        String rutaAlmacenamiento,

        @Min(value = 0, message = "El tamano en bytes no puede ser negativo")
        Long tamanoBytes,

        //Contenido binario codificado en Base64 para el calculo exacto de SHA-256 en el servidor
        String contenidoBase64,

        //Alternativa en texto plano UTF-8 para pruebas REST rapidas sin multipart
        String contenidoTexto,

        Long subidoPor
) {
}
