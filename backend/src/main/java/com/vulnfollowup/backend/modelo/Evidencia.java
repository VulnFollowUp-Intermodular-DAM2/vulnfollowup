package com.vulnfollowup.backend.modelo;

import java.time.OffsetDateTime;

/**
 * Clase POJO (Plain Old Java Object) que representa la tabla 'evidencias' de la BBDD.
 *
 * En el enfoque JDBC con patron DAO (sin JPA/Hibernate):
 * - Actua unicamente como contenedor de datos en memoria (sin anotaciones @Entity).
 * - Almacena los metadatos y la huella criptografica SHA-256 (64 hex) de archivos adjuntos que prueban un hallazgo o su remediacion.
 */
public class Evidencia {

    //1. Atributos que reflejan las columnas de la tabla 'evidencias' en PostgreSQL (V004)

    //clave primaria autoincremental de 64 bits (bigserial en PostgreSQL)
    private Long id;

    //clave foranea obligatoria hacia el hallazgo documentado
    private Long hallazgoId;

    //clave foranea opcional hacia el plan de remediacion vinculado
    private Long remediacionId;

    //nombre original saneado del archivo adjunto
    private String nombreFichero;

    //huella criptografica SHA-256 de 64 caracteres hexadecimales (cumple chk_evidencias_sha256)
    private String hashSha256;

    //tipo MIME del archivo (ej. application/pdf, text/plain, image/png)
    private String tipoMime;

    //ruta de almacenamiento logica o en disco donde se conserva la evidencia
    private String rutaAlmacenamiento;

    //tamano real en bytes del contenido adjunto
    private Long tamanoBytes;

    //clave foranea al usuario que subio la evidencia
    private Long subidoPor;

    //marca temporal de subida gestionada por PostgreSQL
    private OffsetDateTime subidoEn;

    //Constructor vacio, para rellenar con los metodos set cuando se lee el resultado desde la BBDD
    public Evidencia() {
    }

    //Constructor con parametros, para instanciar una nueva evidencia en Java antes de insertarla
    public Evidencia(Long hallazgoId, Long remediacionId, String nombreFichero, String hashSha256,
                     String tipoMime, String rutaAlmacenamiento, Long tamanoBytes, Long subidoPor) {
        this.hallazgoId = hallazgoId;
        this.remediacionId = remediacionId;
        this.nombreFichero = nombreFichero;
        this.hashSha256 = hashSha256;
        this.tipoMime = tipoMime;
        this.rutaAlmacenamiento = rutaAlmacenamiento;
        this.tamanoBytes = tamanoBytes;
        this.subidoPor = subidoPor;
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

    public OffsetDateTime getSubidoEn() {
        return subidoEn;
    }

    public void setSubidoEn(OffsetDateTime subidoEn) {
        this.subidoEn = subidoEn;
    }

    @Override
    public String toString() {
        return "Evidencia{" +
                "id=" + id +
                ", hallazgoId=" + hallazgoId +
                ", remediacionId=" + remediacionId +
                ", nombreFichero='" + nombreFichero + '\'' +
                ", hashSha256='" + hashSha256 + '\'' +
                ", tipoMime='" + tipoMime + '\'' +
                ", tamanoBytes=" + tamanoBytes +
                ", subidoPor=" + subidoPor +
                ", subidoEn=" + subidoEn +
                '}';
    }
}
