package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.ImportacionLote;

import java.util.List;
import java.util.Optional;

public interface ImportacionLoteDao {

    //Inserta un nuevo lote en estado EN_PROCESO y devuelve el objeto con id en iniciadoEn

    ImportacionLote crear (ImportacionLote lote);

    //actualiza contadores, estado final(COMPLETADO / FALLIDO ), detallesError y finalizadoEn
    void actualizarResultado( ImportacionLote lote);

    //Lista historial completo de lotes los más recientes primero)
    List<ImportacionLote> findAll();

    //Consulta un lote concreto por su ID
    Optional<ImportacionLote> findById(Long id);
}
