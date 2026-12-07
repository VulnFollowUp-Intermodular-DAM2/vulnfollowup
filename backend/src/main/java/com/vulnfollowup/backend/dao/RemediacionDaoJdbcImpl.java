package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Remediacion;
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
 * Implementación JDBC pura de {@link RemediacionDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Opera sobre la tabla {@code remediaciones} mediante {@link PreparedStatement} y {@code RETURNING},
 * ofreciendo sobrecargas transaccionales con {@link Connection} para registrar remediaciones y
 * doble verificación de forma atómica junto al cambio de estado del hallazgo.
 * </p>
 */
@Repository
public class RemediacionDaoJdbcImpl implements RemediacionDao {

    private static final Logger log = LoggerFactory.getLogger(RemediacionDaoJdbcImpl.class);

    private final DataSource dataSource;

    public RemediacionDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Consulta base reutilizable con todas las columnas de 'remediaciones'
    private static final String SQL_SELECT_BASE = """
            SELECT id, hallazgo_id, plan_accion, fecha_limite, aplicada_en, remediado_por,
                   verificado, verificado_por, verificado_en, creado_en, actualizado_en
            FROM remediaciones
            """;

    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY id ASC";
    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";
    private static final String SQL_FIND_BY_HALLAZGO = SQL_SELECT_BASE + " WHERE hallazgo_id = ? ORDER BY id ASC";

    //Inserta una nueva remediacion devolviendo id y marcas temporales generadas
    private static final String SQL_INSERT = """
            INSERT INTO remediaciones (hallazgo_id, plan_accion, fecha_limite, aplicada_en,
                                       remediado_por, verificado, verificado_por, verificado_en)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    //Actualiza una remediacion existente (plan, fechas y doble verificacion) refrescando actualizado_en
    private static final String SQL_UPDATE = """
            UPDATE remediaciones
            SET hallazgo_id = ?, plan_accion = ?, fecha_limite = ?, aplicada_en = ?,
                remediado_por = ?, verificado = ?, verificado_por = ?, verificado_en = ?,
                actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING actualizado_en
            """;

    @Override
    public List<Remediacion> findAll() {
        List<Remediacion> lista = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearRemediacion(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar el listado de remediaciones", e);
            throw new RuntimeException("Error al consultar remediaciones", e);
        }
        return lista;
    }

    @Override
    public Optional<Remediacion> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            log.error("Error SQL al buscar remediacion por ID: {}", id, e);
            throw new RuntimeException("Error al buscar remediacion por ID", e);
        }
    }

    @Override
    public Optional<Remediacion> findById(Connection conn, Long id) throws SQLException {
        if (id == null) {
            return Optional.empty();
        }
        try (PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {
            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearRemediacion(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Remediacion> findByHallazgoId(Long hallazgoId) {
        List<Remediacion> lista = new ArrayList<>();
        if (hallazgoId == null) {
            return lista;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_HALLAZGO)) {

            pstmt.setLong(1, hallazgoId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearRemediacion(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar remediaciones para el hallazgo ID: {}", hallazgoId, e);
            throw new RuntimeException("Error al consultar remediaciones por hallazgo", e);
        }
        return lista;
    }

    @Override
    public Remediacion save(Remediacion remediacion) {
        if (remediacion == null) {
            throw new IllegalArgumentException("La remediacion a persistir no puede ser nula");
        }
        try (Connection conn = dataSource.getConnection()) {
            return save(conn, remediacion);
        } catch (SQLException e) {
            log.error("Error SQL al guardar remediacion: {}", remediacion, e);
            throw new RuntimeException("Error al guardar remediacion en base de datos: " + e.getMessage(), e);
        }
    }

    @Override
    public Remediacion save(Connection conn, Remediacion remediacion) throws SQLException {
        if (remediacion == null) {
            throw new IllegalArgumentException("La remediacion a persistir no puede ser nula");
        }
        if (remediacion.getId() == null) {
            try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                setPstmtParametros(pstmt, remediacion);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        remediacion.setId(rs.getLong("id"));
                        remediacion.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                        remediacion.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                    }
                }
            }
        } else {
            try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                setPstmtParametros(pstmt, remediacion);
                pstmt.setLong(9, remediacion.getId());
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        remediacion.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                    }
                }
            }
        }
        return remediacion;
    }

    //metodo auxiliar para asignar los parametros gestionando nulos de fechas y claves foraneas
    private void setPstmtParametros(PreparedStatement pstmt, Remediacion r) throws SQLException {
        pstmt.setLong(1, r.getHallazgoId());
        pstmt.setString(2, r.getPlanAccion());

        if (r.getFechaLimite() != null) {
            pstmt.setDate(3, Date.valueOf(r.getFechaLimite()));
        } else {
            pstmt.setNull(3, Types.DATE);
        }

        if (r.getAplicadaEn() != null) {
            pstmt.setObject(4, r.getAplicadaEn());
        } else {
            pstmt.setNull(4, Types.TIMESTAMP_WITH_TIMEZONE);
        }

        if (r.getRemediadoPor() != null) {
            pstmt.setLong(5, r.getRemediadoPor());
        } else {
            pstmt.setNull(5, Types.BIGINT);
        }

        pstmt.setBoolean(6, r.isVerificado());

        if (r.getVerificadoPor() != null) {
            pstmt.setLong(7, r.getVerificadoPor());
        } else {
            pstmt.setNull(7, Types.BIGINT);
        }

        if (r.getVerificadoEn() != null) {
            pstmt.setObject(8, r.getVerificadoEn());
        } else {
            pstmt.setNull(8, Types.TIMESTAMP_WITH_TIMEZONE);
        }
    }

    //metodo auxiliar que transforma una fila del ResultSet en un objeto Remediacion
    private Remediacion mapearRemediacion(ResultSet rs) throws SQLException {
        Remediacion r = new Remediacion();
        r.setId(rs.getLong("id"));
        r.setHallazgoId(rs.getLong("hallazgo_id"));
        r.setPlanAccion(rs.getString("plan_accion"));

        Date fechaLim = rs.getDate("fecha_limite");
        if (fechaLim != null) {
            r.setFechaLimite(fechaLim.toLocalDate());
        }

        r.setAplicadaEn(rs.getObject("aplicada_en", OffsetDateTime.class));

        long remediadoPor = rs.getLong("remediado_por");
        r.setRemediadoPor(rs.wasNull() ? null : remediadoPor);

        r.setVerificado(rs.getBoolean("verificado"));

        long verificadoPor = rs.getLong("verificado_por");
        r.setVerificadoPor(rs.wasNull() ? null : verificadoPor);

        r.setVerificadoEn(rs.getObject("verificado_en", OffsetDateTime.class));
        r.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        r.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
        return r;
    }
}
