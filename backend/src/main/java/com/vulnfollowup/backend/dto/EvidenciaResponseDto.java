package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Evidencia;

import java.time.OffsetDateTime;

/**
 * Objeto de Transferencia de Datos (DTO) de salida para la entidad Evidencia.
 * Expone los metadatos de trazabilidad, ruta y hash SHA-256 calculado.
 */
public class EvidenciaResponseDto {

    private Long id;
    private Long hallazgoId;
    private Long remediacionId;
    private String nombreFichero;
    private String hashSha256;
    private String tipoMime;
    private String rutaAlmacenamiento;
    private Long tamanoBytes;
    private Long subidoPor;
    private String subidoPorNombre;
    private OffsetDateTime subidoEn;

    public EvidenciaResponseDto() {
    }

    //Factoria basica entidad -> DTO
    public static EvidenciaResponseDto fromEntity(Evidencia ev) {
        if (ev == null) {
            return null;
        }
        EvidenciaResponseDto dto = new EvidenciaResponseDto();
        dto.setId(ev.getId());
        dto.setHallazgoId(ev.getHallazgoId());
        dto.setRemediacionId(ev.getRemediacionId());
        dto.setNombreFichero(ev.getNombreFichero());
        dto.setHashSha256(ev.getHashSha256());
        dto.setTipoMime(ev.getTipoMime());
        dto.setRutaAlmacenamiento(ev.getRutaAlmacenamiento());
        dto.setTamanoBytes(ev.getTamanoBytes());
        dto.setSubidoPor(ev.getSubidoPor());
        dto.setSubidoEn(ev.getSubidoEn());
        return dto;
    }

    //Factoria enriquecida con el nombre de usuario que subio la evidencia
    public static EvidenciaResponseDto fromEntityEnriched(Evidencia ev, String subidoPorNombre) {
        EvidenciaResponseDto dto = fromEntity(ev);
        if (dto != null) {
            dto.setSubidoPorNombre(subidoPorNombre);
        }
        return dto;
    }

    //Getters y setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getHashSha256() {
        return hashSha256;
    }

    public void setHashSha256(String hashSha256) {
        this.hashSha256 = hashSha256;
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

    public Long getSubidoPor() {
        return subidoPor;
    }

    public void setSubidoPor(Long subidoPor) {
        this.subidoPor = subidoPor;
    }

    public String getSubidoPorNombre() {
        return subidoPorNombre;
    }

    public void setSubidoPorNombre(String subidoPorNombre) {
        this.subidoPorNombre = subidoPorNombre;
    }

    public OffsetDateTime getSubidoEn() {
        return subidoEn;
    }

    public void setSubidoEn(OffsetDateTime subidoEn) {
        this.subidoEn = subidoEn;
    }
}
