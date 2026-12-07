package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Vulnerabilidad;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Vulnerabilidad} sobre JDBC puro ({@code ADR-004}).
 * Gestiona el catálogo CVE/CVSS y soporta inserción o actualización transaccional por lotes.
 */
public interface VulnerabilidadDao {

    /**
     * Obtiene el catálogo completo de vulnerabilidades registradas en PostgreSQL.
     *
     * @return lista completa de vulnerabilidades.
     */
    List<Vulnerabilidad> findAll();

    /**
     * Busca una vulnerabilidad por su identificador primario autoincremental.
     *
     * @param id identificador de la vulnerabilidad.
     * @return {@link Optional} con la vulnerabilidad encontrada, o vacío si no existe.
     */
    Optional<Vulnerabilidad> findById(Long id);

    /**
     * Busca una vulnerabilidad por su código normalizado CVE o interno (p. ej. {@code CVE-2024-3094}).
     *
     * @param cve código identificador CVE.
     * @return {@link Optional} con la vulnerabilidad coincidente, o vacío si no existe.
     */
    Optional<Vulnerabilidad> findByCve(String cve);

    /**
     * Guarda una nueva vulnerabilidad ({@code INSERT}) o actualiza una existente ({@code UPDATE}).
     *
     * @param vulnerabilidad entidad a persistir.
     * @return vulnerabilidad persistida.
     */
    Vulnerabilidad save(Vulnerabilidad vulnerabilidad);

    /**
     * Inserta o actualiza por {@code cve_id} reutilizando una {@link Connection} transaccional compartida
     * durante importaciones masivas. La implementación no cierra ni confirma {@code conn}.
     *
     * @param vulnerabilidad entidad validada a insertar o actualizar.
     * @param conn conexión JDBC abierta dentro de una transacción de lote.
     * @return vulnerabilidad resultante persistida.
     * @throws SQLException si se produce un error SQL que obligue a abortar el lote y hacer rollback.
     */
    Vulnerabilidad upsert(Vulnerabilidad vulnerabilidad, Connection conn) throws SQLException;
}
