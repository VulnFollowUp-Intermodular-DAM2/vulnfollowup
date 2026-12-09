package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Contrato;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JDBC pura de {@link ContratoDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Gestiona la persistencia y consultas SLA/DORA sobre la tabla {@code contratos} mediante
 * {@link PreparedStatement}, mapeo de fechas SQL y cláusulas {@code RETURNING}.
 * </p>
 */
@Repository
public class ContratoDaoJdbcImpl implements ContratoDao {

    private static final Logger log = LoggerFactory.getLogger(ContratoDaoJdbcImpl.class);

    private final DataSource dataSource;

    public ContratoDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Consulta base reutilizable con todas las columnas de la tabla 'contratos'
    private static final String SQL_SELECT_BASE = """
            SELECT id, proveedor_id, codigo_referencia, descripcion,
                   fecha_inicio, fecha_fin, nivel_sla, activo, creado_en, actualizado_en
            FROM contratos
            """;

    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY id ASC";
    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";
    private static final String SQL_FIND_BY_CODIGO = SQL_SELECT_BASE + " WHERE UPPER(codigo_referencia) = UPPER(?)";
    private static final String SQL_FIND_BY_PROVEEDOR = SQL_SELECT_BASE + " WHERE proveedor_id = ? ORDER BY id ASC";

    //Consultas DORA: contratos activos vencidos o proximos a vencer respecto a una fecha de corte
    private static final String SQL_FIND_VENCIDOS = SQL_SELECT_BASE +
            " WHERE activo = TRUE AND fecha_fin IS NOT NULL AND fecha_fin < ? ORDER BY fecha_fin ASC, id ASC";

    private static final String SQL_FIND_PROXIMOS_A_VENCER = SQL_SELECT_BASE +
            " WHERE activo = TRUE AND fecha_fin IS NOT NULL AND fecha_fin >= ? AND fecha_fin <= ? ORDER BY fecha_fin ASC, id ASC";

    private static final String SQL_INSERT = """
            INSERT INTO contratos (proveedor_id, codigo_referencia, descripcion,
                                   fecha_inicio, fecha_fin, nivel_sla, activo)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    private static final String SQL_UPDATE = """
            UPDATE contratos
            SET proveedor_id = ?, codigo_referencia = ?, descripcion = ?,
                fecha_inicio = ?, fecha_fin = ?, nivel_sla = ?, activo = ?,
                actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING actualizado_en
            """;

    private static final String SQL_DESACTIVAR = """
            UPDATE contratos
            SET activo = FALSE, actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    @Override
    public List<Contrato> findAll() {
        return ejecutarConsultaLista(SQL_FIND_ALL, "consultar el listado de contratos", pstmt -> {
        });
    }

    @Override
    public Optional<Contrato> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return ejecutarConsultaUnica(SQL_FIND_BY_ID, "buscar contrato por ID", pstmt -> pstmt.setInt(1, id));
    }

    @Override
    public Optional<Contrato> findByCodigoReferencia(String codigoReferencia) {
        if (codigoReferencia == null || codigoReferencia.isBlank()) {
            return Optional.empty();
        }
        return ejecutarConsultaUnica(SQL_FIND_BY_CODIGO, "buscar contrato por codigo de referencia",
                pstmt -> pstmt.setString(1, codigoReferencia.trim()));
    }

    @Override
    public List<Contrato> findByProveedorId(Integer proveedorId) {
        if (proveedorId == null) {
            return List.of();
        }
        return ejecutarConsultaLista(SQL_FIND_BY_PROVEEDOR, "consultar contratos por proveedor",
                pstmt -> pstmt.setInt(1, proveedorId));
    }

    @Override
    public List<Contrato> findVencidos(LocalDate fechaCorte) {
        if (fechaCorte == null) {
            return List.of();
        }
        return ejecutarConsultaLista(SQL_FIND_VENCIDOS, "consultar contratos vencidos DORA",
                pstmt -> pstmt.setDate(1, Date.valueOf(fechaCorte)));
    }

    @Override
    public List<Contrato> findProximosAVencer(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || hasta.isBefore(desde)) {
            return List.of();
        }
        return ejecutarConsultaLista(SQL_FIND_PROXIMOS_A_VENCER, "consultar contratos proximos a vencer DORA", pstmt -> {
            pstmt.setDate(1, Date.valueOf(desde));
            pstmt.setDate(2, Date.valueOf(hasta));
        });
    }

    @Override
    public Contrato save(Contrato contrato) {
        if (contrato == null) {
            throw new IllegalArgumentException("El contrato a persistir no puede ser nulo");
        }
        try (Connection conn = dataSource.getConnection()) {
            if (contrato.getId() == null) {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                    setPstmtParametros(pstmt, contrato);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            contrato.setId(rs.getInt("id"));
                            contrato.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                            contrato.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            } else {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                    setPstmtParametros(pstmt, contrato);
                    pstmt.setInt(8, contrato.getId());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            contrato.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            }
            return contrato;
        } catch (SQLException e) {
            log.error("Error SQL al guardar contrato: {}", contrato, e);
            throw new RuntimeException("Error al guardar contrato en base de datos: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean desactivar(Integer id) {
        if (id == null) {
            return false;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_DESACTIVAR)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Error SQL al desactivar contrato con ID: {}", id, e);
            throw new RuntimeException("Error al desactivar contrato", e);
        }
    }

    //Interfaz funcional interna para parametrizar PreparedStatement sin duplicar manejo de conexiones
    @FunctionalInterface
    private interface SqlBinder {
        void bind(PreparedStatement pstmt) throws SQLException;
    }

    private List<Contrato> ejecutarConsultaLista(String sql, String contextoError, SqlBinder binder) {
        List<Contrato> lista = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            binder.bind(pstmt);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearContrato(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al {}", contextoError, e);
            throw new RuntimeException("Error al " + contextoError, e);
        }
        return lista;
    }

    private Optional<Contrato> ejecutarConsultaUnica(String sql, String contextoError, SqlBinder binder) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            binder.bind(pstmt);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearContrato(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al {}", contextoError, e);
            throw new RuntimeException("Error al " + contextoError, e);
        }
        return Optional.empty();
    }

    private void setPstmtParametros(PreparedStatement pstmt, Contrato c) throws SQLException {
        pstmt.setInt(1, c.getProveedorId());
        pstmt.setString(2, c.getCodigoReferencia());
        pstmt.setString(3, c.getDescripcion());
        pstmt.setDate(4, Date.valueOf(c.getFechaInicio()));

        if (c.getFechaFin() != null) {
            pstmt.setDate(5, Date.valueOf(c.getFechaFin()));
        } else {
            pstmt.setNull(5, Types.DATE);
        }

        pstmt.setString(6, c.getNivelSla());
        pstmt.setBoolean(7, c.isActivo());
    }

    private Contrato mapearContrato(ResultSet rs) throws SQLException {
        Contrato c = new Contrato();
        c.setId(rs.getInt("id"));
        c.setProveedorId(rs.getInt("proveedor_id"));
        c.setCodigoReferencia(rs.getString("codigo_referencia"));
        c.setDescripcion(rs.getString("descripcion"));

        Date ini = rs.getDate("fecha_inicio");
        if (ini != null) {
            c.setFechaInicio(ini.toLocalDate());
        }

        Date fin = rs.getDate("fecha_fin");
        if (fin != null) {
            c.setFechaFin(fin.toLocalDate());
        }

        c.setNivelSla(rs.getString("nivel_sla"));
        c.setActivo(rs.getBoolean("activo"));
        c.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        c.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
        return c;
    }
}
