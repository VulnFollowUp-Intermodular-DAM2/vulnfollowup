package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Hallazgo;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Hallazgo} sobre JDBC puro ({@code ADR-004}).
 * Incluye variantes transaccionales que reciben una {@link Connection} abierta y gestionada por el servicio.
 */
public interface HallazgoDao {

    /**
     * Obtiene la lista completa de hallazgos registrados en PostgreSQL.
     *
     * @return listado completo de hallazgos.
     */
    List<Hallazgo> findAll();

    /**
     * Busca un hallazgo por su identificador primario obteniendo una conexión del pool.
     *
     * @param id identificador del hallazgo.
     * @return {@link Optional} con el hallazgo encontrado, o vacío si no existe.
     */
    Optional<Hallazgo> findById(Long id);

    /**
     * Busca un hallazgo por identificador reutilizando una conexión transaccional gestionada por el servicio.
     * La implementación no cierra ni confirma {@code conn}.
     *
     * @param conn conexión JDBC abierta dentro de una transacción activa.
     * @param id identificador del hallazgo.
     * @return {@link Optional} con el hallazgo encontrado, o vacío si no existe.
     * @throws SQLException si ocurre un error SQL durante la consulta.
     */
    Optional<Hallazgo> findById(Connection conn, Long id) throws SQLException;

    /**
     * Obtiene todos los hallazgos asociados a un activo concreto.
     *
     * @param activoId identificador del activo tecnológico.
     * @return lista de hallazgos detectados sobre el activo.
     */
    List<Hallazgo> findByActivoId(Long activoId);

    /**
     * Filtra los hallazgos que se encuentran en un estado determinado del ciclo de vida.
     *
     * @param estado estado objetivo (p. ej. {@code ABIERTO}, {@code EN_REMEDIACION}, {@code RESUELTO}).
     * @return listado de hallazgos en ese estado.
     */
    List<Hallazgo> findByEstado(String estado);

    /**
     * Busca si ya existe un hallazgo registrado para la pareja única {@code (activoId, vulnerabilidadId)}.
     *
     * @param activoId identificador del activo.
     * @param vulnerabilidadId identificador de la vulnerabilidad.
     * @return {@link Optional} con el hallazgo existente si hay coincidencia.
     */
    Optional<Hallazgo> findByActivoIdAndVulnerabilidadId(Long activoId, Long vulnerabilidadId);

    /**
     * Persiste un nuevo hallazgo ({@code INSERT}) o actualiza su estado ({@code UPDATE}) en autocommit.
     *
     * @param hallazgo entidad a guardar.
     * @return hallazgo persistido con identificador y marcas temporales actualizadas.
     */
    Hallazgo save(Hallazgo hallazgo);

    /**
     * Persiste o actualiza un hallazgo reutilizando una conexión transaccional gestionada por el servicio.
     * La implementación no cierra ni confirma {@code conn}.
     *
     * @param conn conexión JDBC con transacción abierta.
     * @param hallazgo entidad a insertar o actualizar.
     * @return hallazgo persistido dentro de la transacción actual.
     * @throws SQLException si se produce un fallo SQL al ejecutar la sentencia.
     */
    Hallazgo save(Connection conn, Hallazgo hallazgo) throws SQLException;

    /**
     * Actualiza únicamente el estado de un hallazgo dentro de una transacción JDBC existente.
     * La implementación no cierra ni confirma {@code conn}.
     *
     * @param conn conexión JDBC abierta por la capa de servicio.
     * @param hallazgoId identificador del hallazgo a transicionar.
     * @param nuevoEstado nuevo estado validado del ciclo de vida.
     * @return {@code true} si se actualizó la fila del hallazgo.
     * @throws SQLException si se produce un fallo SQL durante la actualización.
     */
    boolean actualizarEstado(Connection conn, Long hallazgoId, String nuevoEstado) throws SQLException;
}
