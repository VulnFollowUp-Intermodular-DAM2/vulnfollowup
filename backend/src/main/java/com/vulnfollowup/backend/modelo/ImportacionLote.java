package com.vulnfollowup.backend.modelo;


import java.time.OffsetDateTime;

/** POJO que representa una fila de la tabla "importaciones_lote" (Migracion V004).
 * Registre el historial,  estado y contadores de cad lote JSON importado en segundo plano.
 *
 *
 */

public class ImportacionLote {
    private Long id;
    private String nombreFichero;
    private int totalRegistros;
    private int registrosExito;
    private int registrosError;
    private String estado;
    private String detallesError;
    private Long ejecutadoPor;
    private OffsetDateTime iniciadoEn;
    private OffsetDateTime finalizadoEn;

    // Constructores
    public ImportacionLote(){
    }

        public ImportacionLote(String nombreFichero, Long ejecutadoPor){
        this.nombreFichero = nombreFichero;
        this.ejecutadoPor = ejecutadoPor;
        this.estado = "EN_PROCESO";



    }


    // GETTERS Y SETTERS


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombreFichero() {
        return nombreFichero;
    }

    public void setNombreFichero(String nombreFichero) {
        this.nombreFichero = nombreFichero;
    }

    public int getTotalRegistros() {
        return totalRegistros;
    }

    public void setTotalRegistros(int totalRegistros) {
        this.totalRegistros = totalRegistros;
    }

    public int getRegistrosExito() {
        return registrosExito;
    }

    public void setRegistrosExito(int registrosExito) {
        this.registrosExito = registrosExito;
    }

    public int getRegistrosError() {
        return registrosError;
    }

    public void setRegistrosError(int registrosError) {
        this.registrosError = registrosError;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getDetallesError() {
        return detallesError;
    }

    public void setDetallesError(String detallesError) {
        this.detallesError = detallesError;
    }

    public Long getEjecutadoPor() {
        return ejecutadoPor;
    }

    public void setEjecutadoPor(Long ejecutadoPor) {
        this.ejecutadoPor = ejecutadoPor;
    }

    public OffsetDateTime getIniciadoEn() {
        return iniciadoEn;
    }

    public void setIniciadoEn(OffsetDateTime iniciadoEn) {
        this.iniciadoEn = iniciadoEn;
    }

    public OffsetDateTime getFinalizadoEn() {
        return finalizadoEn;
    }

    public void setFinalizadoEn(OffsetDateTime finalizadoEn) {
        this.finalizadoEn = finalizadoEn;
    }



}
