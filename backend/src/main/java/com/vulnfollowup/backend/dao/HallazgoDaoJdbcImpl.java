package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Hallazgo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JDBC pura de {@link HallazgoDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Ejecuta consultas e inserciones parametrizadas con {@code RETURNING} sobre {@code hallazgos}
 * e incluye sobrecargas que aceptan una {@link Connection} externa para participar en
 * transacciones JDBC atómicas coordinadas por la capa de servicio.
 * </p>
 */
@Repository
public class HallazgoDaoJdbcImpl implements HallazgoDao {

    private static final Logger log = LoggerFactory.getLogger(HallazgoDaoJdbcImpl.class);

    private final DataSource dataSource;

    public HallazgoDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Consulta base para seleccionar todas las columnas de la tabla 'hallazgos'
    private static final String SQL_SELECT_BASE = """
            SELECT id, activo_id, vulnerabilidad_id, estado, prioridad,
                   detectado_en, asignado_a, fecha_limite, creado_en, actualizado_en
            FROM hallazgos
            """;

    //Consulta de todos los hallazgos ordenados ascendentemente por ID
    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY id ASC";

    //Consulta de un hallazgo por su identificador primario
    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";

    //Consulta de hallazgos filtrados por el activo tecnológico asociado
    private static final String SQL_FIND_BY_ACTIVO = SQL_SELECT_BASE + " WHERE activo_id = ? ORDER BY id ASC";

    //Consulta de hallazgos filtrados por su estado en el ciclo de vida
    private static final String SQL_FIND_BY_ESTADO = SQL_SELECT_BASE + " WHERE estado = ? ORDER BY id ASC";

    //Consulta para verificar si ya existe la combinacion unica activo-vulnerabilidad
    private static final String SQL_FIND_BY_ACTIVO_AND_VULN = SQL_SELECT_BASE + " WHERE activo_id = ? AND vulnerabilidad_id = ?";

    //Sentencia SQL para actualizar unicamente el estado y refrescar la marca temporal de auditoria
    private static final String SQL_ACTUALIZAR_ESTADO = """
            UPDATE hallazgos
            SET estado = ?, actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    //Sentencia SQL para insertar un nuevo hallazgo y retornar los datos autogenerados
    private static final String SQL_INSERT = """
            INSERT INTO hallazgos (activo_id, vulnerabilidad_id, estado, prioridad,
                                   detectado_en, asignado_a, fecha_limite)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    //Sentencia SQL para actualizar un hallazgo existente
    private static final String SQL_UPDATE = """
            UPDATE hallazgos
            SET activo_id = ?, vulnerabilidad_id = ?, estado = ?, prioridad = ?,
                detectado_en = ?, asignado_a = ?, fecha_limite = ?,
                actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING actualizado_en
            """;

    @Override
    public List<Hallazgo> findAll() {
        List<Hallazgo> lista = new ArrayList<>();
        //try-with-resources: gestion segura de conexion y cursor
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearHallazgo(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar el listado completo de hallazgos", e);
            throw new RuntimeException("Error al consultar hallazgos", e);
        }
        return lista;
    }

    @Override
    public Optional<Hallazgo> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            log.error("Error SQL al buscar hallazgo por ID: {}", id, e);
            throw new RuntimeException("Error al buscar hallazgo por ID", e);
        }
    }

    @Override
    public Optional<Hallazgo> findById(Connection conn, Long id) throws SQLException {
        if (id == null) {
            return Optional.empty();
        }
        try (PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearHallazgo(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Hallazgo> findByActivoId(Long activoId) {
        List<Hallazgo> lista = new ArrayList<>();
        if (activoId == null) {
            return lista;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ACTIVO)) {

            pstmt.setLong(1, activoId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearHallazgo(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar hallazgos para el activo ID: {}", activoId, e);
            throw new RuntimeException("Error al consultar hallazgos por activo", e);
        }
        return lista;
    }

    @Override
    public List<Hallazgo> findByEstado(String estado) {
        List<Hallazgo> lista = new ArrayList<>();
        if (estado == null || estado.isBlank()) {
            return lista;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ESTADO)) {

            pstmt.setString(1, estado.trim().toUpperCase());
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearHallazgo(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar hallazgos con estado: {}", estado, e);
            throw new RuntimeException("Error al consultar hallazgos por estado", e);
        }
        return lista;
    }

    @Override
    public Optional<Hallazgo> findByActivoIdAndVulnerabilidadId(Long activoId, Long vulnerabilidadId) {
        if (activoId == null || vulnerabilidadId == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ACTIVO_AND_VULN)) {

            pstmt.setLong(1, activoId);
            pstmt.setLong(2, vulnerabilidadId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearHallazgo(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar hallazgo por activo {} y vulnerabilidad {}: {}", activoId, vulnerabilidadId, e.getMessage());
            throw new RuntimeException("Error al verificar unicidad de hallazgo", e);
        }
        return Optional.empty();
    }

    @Override
    public Hallazgo save(Hallazgo hallazgo) {
        if (hallazgo == null) {
            throw new IllegalArgumentException("El hallazgo a persistir no puede ser nulo");
        }

        try (Connection conn = dataSource.getConnection()) {
            return save(conn, hallazgo);
        } catch (SQLException e) {
            log.error("Error SQL al guardar hallazgo: {}", hallazgo, e);
            throw new RuntimeException("Error al guardar hallazgo en base de datos: " + e.getMessage(), e);
        }
    }

    @Override
    public Hallazgo save(Connection conn, Hallazgo hallazgo) throws SQLException {
        if (hallazgo == null) {
            throw new IllegalArgumentException("El hallazgo a persistir no puede ser nulo");
        }
        //Caso 1: Si no tiene ID asignado, ejecutamos un INSERT
        if (hallazgo.getId() == null) {
            try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                setPstmtParametros(pstmt, hallazgo);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        hallazgo.setId(rs.getLong("id"));
                        hallazgo.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                        hallazgo.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                    }
                }
            }
        } else {
            //Caso 2: Si ya tiene ID, ejecutamos un UPDATE
            try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                setPstmtParametros(pstmt, hallazgo);
                pstmt.setLong(8, hallazgo.getId());
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        hallazgo.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                    }
                }
            }
        }
        return hallazgo;
    }

    @Override
    public boolean actualizarEstado(Connection conn, Long hallazgoId, String nuevoEstado) throws SQLException {
        if (hallazgoId == null || nuevoEstado == null || nuevoEstado.isBlank()) {
            return false;
        }
        try (PreparedStatement pstmt = conn.prepareStatement(SQL_ACTUALIZAR_ESTADO)) {
            pstmt.setString(1, nuevoEstado.trim().toUpperCase());
            pstmt.setLong(2, hallazgoId);
            return pstmt.executeUpdate() > 0;
        }
    }

    //metodo auxiliar para setear los parametros del PreparedStatement gestionando nulos en fecha limite y asignado_a
    private void setPstmtParametros(PreparedStatement pstmt, Hallazgo h) throws SQLException {
        pstmt.setLong(1, h.getActivoId());
        pstmt.setLong(2, h.getVulnerabilidadId());
        pstmt.setString(3, h.getEstado());
        pstmt.setString(4, h.getPrioridad());
        pstmt.setObject(5, h.getDetectadoEn() != null ? h.getDetectadoEn() : OffsetDateTime.now());

        if (h.getAsignadoA() != null) {
            pstmt.setLong(6, h.getAsignadoA());
        } else {
            pstmt.setNull(6, Types.BIGINT);
        }

        if (h.getFechaLimite() != null) {
            pstmt.setDate(7, Date.valueOf(h.getFechaLimite()));
        } else {
            pstmt.setDate(7, null);
        }
    }

    //metodo auxiliar que transforma una fila del ResultSet en un objeto Hallazgo
    private Hallazgo mapearHallazgo(ResultSet rs) throws SQLException {
        Hallazgo h = new Hallazgo();
        h.setId(rs.getLong("id"));
        h.setActivoId(rs.getLong("activo_id"));
        h.setVulnerabilidadId(rs.getLong("vulnerabilidad_id"));
        h.setEstado(rs.getString("estado"));
        h.setPrioridad(rs.getString("prioridad"));
        h.setDetectadoEn(rs.getObject("detectado_en", OffsetDateTime.class));

        long asignado = rs.getLong("asignado_a");
        h.setAsignadoA(rs.wasNull() ? null : asignado);

        Date fechaLim = rs.getDate("fecha_limite");
        if (fechaLim != null) {
            h.setFechaLimite(fechaLim.toLocalDate());
        }

        h.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        h.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
        return h;
    }
}

