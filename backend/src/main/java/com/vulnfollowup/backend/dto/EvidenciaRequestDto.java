package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Objeto de Transferencia de Datos (DTO) de entrada para registrar evidencias mediante JSON.
 * Permite calcular la huella SHA-256 real sobre contenido Base64, texto UTF-8 o metadatos del archivo.
 */
public class EvidenciaRequestDto {

    @NotNull(message = "El campo 'hallazgoId' es obligatorio")
    private Long hallazgoId;

    private Long remediacionId;

    @NotBlank(message = "El nombre del fichero es obligatorio")
    @Size(max = 255, message = "El nombre del fichero no puede superar los 255 caracteres")
    private String nombreFichero;

    @NotBlank(message = "El tipo MIME es obligatorio")
    @Size(max = 100, message = "El tipo MIME no puede superar los 100 caracteres")
    private String tipoMime;

    @Size(max = 500, message = "La ruta de almacenamiento no puede superar los 500 caracteres")
    private String rutaAlmacenamiento;

    @Min(value = 0, message = "El tamano en bytes no puede ser negativo")
    private Long tamanoBytes;

    //Contenido binario codificado en Base64 para el calculo exacto de SHA-256 en el servidor
    private String contenidoBase64;

    //Alternativa en texto plano UTF-8 para pruebas REST rapidas sin multipart
    private String contenidoTexto;

    private Long subidoPor;

    public EvidenciaRequestDto() {
    }

    //Getters y setters

    public Long getHallazgoId() {
        return hallazgoId;
    }

    public void setHallazgoId(Long hallazgoId) {
        this.hallazgoId = hallazgoId;
    }

    public Long getRemediacionId() {
        return remediacionId;
    }

    public void setRemediacionId(Long remediacionId) {
        this.remediacionId = remediacionId;
    }

    public String getNombreFichero() {
        return nombreFichero;
    }

    public void setNombreFichero(String nombreFichero) {
        this.nombreFichero = nombreFichero;
    }

    public String getTipoMime() {
        return tipoMime;
    }

    public void setTipoMime(String tipoMime) {
        this.tipoMime = tipoMime;
    }

    public String getRutaAlmacenamiento() {
        return rutaAlmacenamiento;
    }

    public void setRutaAlmacenamiento(String rutaAlmacenamiento) {
        this.rutaAlmacenamiento = rutaAlmacenamiento;
    }

    public Long getTamanoBytes() {
        return tamanoBytes;
    }

    public void setTamanoBytes(Long tamanoBytes) {
        this.tamanoBytes = tamanoBytes;
    }

    public String getContenidoBase64() {
        return contenidoBase64;
    }

    public void setContenidoBase64(String contenidoBase64) {
        this.contenidoBase64 = contenidoBase64;
    }

    public String getContenidoTexto() {
        return contenidoTexto;
    }

    public void setContenidoTexto(String contenidoTexto) {
        this.contenidoTexto = contenidoTexto;
    }

    public Long getSubidoPor() {
        return subidoPor;
    }

    public void setSubidoPor(Long subidoPor) {
        this.subidoPor = subidoPor;
    }
}
