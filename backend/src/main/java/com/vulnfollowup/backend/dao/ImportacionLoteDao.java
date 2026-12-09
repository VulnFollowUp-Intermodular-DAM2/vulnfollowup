package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.ImportacionLote;

import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link ImportacionLote} sobre JDBC puro ({@code ADR-004}).
 * Registra el seguimiento y métricas de los lotes de importación masiva en segundo plano.
 */
public interface ImportacionLoteDao {

    /**
     * Inserta un nuevo lote en estado {@code EN_PROCESO} y devuelve el objeto con su ID e {@code iniciadoEn}.
     *
     * @param lote entidad inicial con nombre de fichero y usuario ejecutor.
     * @return lote recién persistido con clave primaria generada.
     */
    ImportacionLote crear(ImportacionLote lote);

    /**
     * Actualiza los contadores, estado final ({@code COMPLETADO} o {@code FALLIDO}),
     * detalles de error y fecha {@code finalizadoEn} del lote.
     *
     * @param lote lote actualizado tras concluir el procesamiento o el rollback.
     */
    void actualizarResultado(ImportacionLote lote);

    /**
     * Lista el historial completo de lotes ordenados de más reciente a más antiguo.
     *
     * @return lista completa de lotes registrados.
     */
    List<ImportacionLote> findAll();

    /**
     * Consulta un lote de importación concreto por su identificador primario.
     *
     * @param id identificador del lote.
     * @return {@link Optional} con el lote encontrado, o vacío si no existe.
     */
    Optional<ImportacionLote> findById(Long id);
}
