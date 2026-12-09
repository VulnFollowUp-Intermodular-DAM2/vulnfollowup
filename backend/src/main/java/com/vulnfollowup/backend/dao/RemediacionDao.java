package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Remediacion;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Remediacion} sobre JDBC puro ({@code ADR-004}).
 * Incluye operaciones transaccionales que comparten {@link Connection} con {@link HallazgoDao}
 * para mantener atómicos el plan de remediación y la transición del hallazgo.
 */
public interface RemediacionDao {

    /**
     * Obtiene todas las remediaciones registradas ordenadas por identificador.
     *
     * @return lista completa de remediaciones.
     */
    List<Remediacion> findAll();

    /**
     * Busca una remediación por su clave primaria autoincremental usando el pool.
     *
     * @param id identificador de la remediación.
     * @return {@link Optional} con la remediación encontrada, o vacío si no existe.
     */
    Optional<Remediacion> findById(Long id);

    /**
     * Busca una remediación por identificador reutilizando una conexión transaccional abierta por el servicio.
     * La implementación no cierra ni confirma {@code conn}.
     *
     * @param conn conexión JDBC activa dentro de la transacción.
     * @param id identificador de la remediación.
     * @return {@link Optional} con la remediación encontrada, o vacío si no existe.
     * @throws SQLException si se produce un error SQL en la consulta.
     */
    Optional<Remediacion> findById(Connection conn, Long id) throws SQLException;

    /**
     * Obtiene todas las remediaciones asociadas a un hallazgo concreto.
     *
     * @param hallazgoId identificador del hallazgo padre.
     * @return lista de remediaciones vinculadas al hallazgo.
     */
    List<Remediacion> findByHallazgoId(Long hallazgoId);

    /**
     * Persiste una nueva remediación ({@code INSERT}) o actualiza sus datos y verificación ({@code UPDATE}).
     *
     * @param remediacion entidad a guardar en modo autocommit.
     * @return remediación persistida.
     */
    Remediacion save(Remediacion remediacion);

    /**
     * Persiste o actualiza una remediación dentro de una transacción JDBC existente.
     * La implementación no cierra ni confirma {@code conn}.
     *
     * @param conn conexión JDBC gestionada por el servicio.
     * @param remediacion entidad de remediación a insertar o actualizar.
     * @return remediación persistida dentro de la transacción.
     * @throws SQLException si ocurre un fallo SQL al ejecutar la sentencia.
     */
    Remediacion save(Connection conn, Remediacion remediacion) throws SQLException;
}
