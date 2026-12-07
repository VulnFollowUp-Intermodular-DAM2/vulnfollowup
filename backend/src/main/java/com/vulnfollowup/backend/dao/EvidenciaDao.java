package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Evidencia;

import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Evidencia} sobre JDBC puro ({@code ADR-004}).
 * Gestiona la persistencia de metadatos y huellas criptográficas SHA-256 de evidencias técnicas.
 */
public interface EvidenciaDao {

    /**
     * Obtiene todas las evidencias registradas ordenadas por identificador.
     *
     * @return listado completo de evidencias.
     */
    List<Evidencia> findAll();

    /**
     * Busca una evidencia por su clave primaria autoincremental.
     *
     * @param id identificador de la evidencia.
     * @return {@link Optional} con la evidencia encontrada, o vacío si no existe.
     */
    Optional<Evidencia> findById(Long id);

    /**
     * Obtiene todas las evidencias adjuntas a un hallazgo concreto.
     *
     * @param hallazgoId identificador del hallazgo padre.
     * @return listado de evidencias vinculadas al hallazgo.
     */
    List<Evidencia> findByHallazgoId(Long hallazgoId);

    /**
     * Obtiene todas las evidencias vinculadas a una remediación concreta.
     *
     * @param remediacionId identificador del plan de remediación.
     * @return listado de evidencias asociadas a la remediación.
     */
    List<Evidencia> findByRemediacionId(Long remediacionId);

    /**
     * Persiste una nueva evidencia ({@code INSERT}) o actualiza sus metadatos ({@code UPDATE}).
     *
     * @param evidencia entidad a guardar en PostgreSQL.
     * @return evidencia persistida con su identificador y fecha de subida.
     */
    Evidencia save(Evidencia evidencia);
}
