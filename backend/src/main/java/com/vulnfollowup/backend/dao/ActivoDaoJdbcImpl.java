package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.conexion.DatabaseConnection;
import com.vulnfollowup.backend.modelo.Activo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class ActivoDaoJdbcImpl implements ActivoDao {

    private static final Logger log = LoggerFactory.getLogger(ActivoDaoJdbcImpl.class);

    private static final String SQL_SELECT_BASE = """
            SELECT id, nombre, codigo_inventario, tipo_activo,
                   host(direccion_ip) AS direccion_ip, fqdn, ubicacion, criticidad,
                   responsable_id, proveedor_id, contrato_id, activo, creado_en, actualizado_en
            FROM activos
            """;

    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY id ASC";

    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";

    private static final String SQL_FIND_BY_CODIGO = SQL_SELECT_BASE + " WHERE codigo_inventario = ?";

    private static final String SQL_FIND_BY_CRITICIDAD = SQL_SELECT_BASE + " WHERE criticidad = ? ORDER BY id ASC";

    private static final String SQL_INSERT = """
            INSERT INTO activos (nombre, codigo_inventario, tipo_activo, direccion_ip, fqdn,
                                 ubicacion, criticidad, responsable_id, proveedor_id, contrato_id, activo)
            VALUES (?, ?, ?, ?::inet, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    private static final String SQL_UPDATE = """
            UPDATE activos
            SET nombre = ?, codigo_inventario = ?, tipo_activo = ?, direccion_ip = ?::inet,
                fqdn = ?, ubicacion = ?, criticidad = ?, responsable_id = ?, proveedor_id = ?,
                contrato_id = ?, activo = ?, actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING actualizado_en
            """;

    @Override
    public List<Activo> findAll() {
        List<Activo> lista = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearActivo(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar el listado completo de activos", e);
            throw new RuntimeException("Error al consultar activos", e);
        }
        return lista;
    }

    @Override
    public Optional<Activo> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearActivo(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar activo por ID: {}", id, e);
            throw new RuntimeException("Error al buscar activo por ID", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Activo> findByCodigoInventario(String codigoInventario) {
        if (codigoInventario == null || codigoInventario.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_CODIGO)) {

            pstmt.setString(1, codigoInventario);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearActivo(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar activo por código de inventario: {}", codigoInventario, e);
            throw new RuntimeException("Error al buscar activo por código de inventario", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Activo> findByCriticidad(String criticidad) {
        List<Activo> lista = new ArrayList<>();
        if (criticidad == null || criticidad.isBlank()) {
            return lista;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_CRITICIDAD)) {

            pstmt.setString(1, criticidad);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearActivo(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar activos por criticidad: {}", criticidad, e);
            throw new RuntimeException("Error al buscar activos por criticidad", e);
        }
        return lista;
    }

    @Override
    public Activo save(Activo activo) {
        if (activo == null) {
            throw new IllegalArgumentException("El activo a persistir no puede ser nulo");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (activo.getId() == null) {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                    setPstmtParametros(pstmt, activo);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            activo.setId(rs.getLong("id"));
                            activo.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                            activo.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            } else {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                    setPstmtParametros(pstmt, activo);
                    pstmt.setLong(12, activo.getId());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            activo.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            }
            return activo;
        } catch (SQLException e) {
            log.error("Error SQL al guardar activo: {}", activo, e);
            throw new RuntimeException("Error al guardar activo", e);
        }
    }

    private void setPstmtParametros(PreparedStatement pstmt, Activo activo) throws SQLException {
        pstmt.setString(1, activo.getNombre());
        pstmt.setString(2, activo.getCodigoInventario());
        pstmt.setString(3, activo.getTipoActivo());

        if (activo.getDireccionIp() != null && !activo.getDireccionIp().isBlank()) {
            pstmt.setString(4, activo.getDireccionIp());
        } else {
            pstmt.setString(4, null);
        }

        pstmt.setString(5, activo.getFqdn());
        pstmt.setString(6, activo.getUbicacion());
        pstmt.setString(7, activo.getCriticidad());

        if (activo.getResponsableId() != null) {
            pstmt.setLong(8, activo.getResponsableId());
        } else {
            pstmt.setNull(8, Types.BIGINT);
        }

        if (activo.getProveedorId() != null) {
            pstmt.setInt(9, activo.getProveedorId());
        } else {
            pstmt.setNull(9, Types.INTEGER);
        }

        if (activo.getContratoId() != null) {
            pstmt.setInt(10, activo.getContratoId());
        } else {
            pstmt.setNull(10, Types.INTEGER);
        }

        pstmt.setBoolean(11, activo.isActivo());
    }

    private Activo mapearActivo(ResultSet rs) throws SQLException {
        Activo a = new Activo();
        a.setId(rs.getLong("id"));
        a.setNombre(rs.getString("nombre"));
        a.setCodigoInventario(rs.getString("codigo_inventario"));
        a.setTipoActivo(rs.getString("tipo_activo"));
        a.setDireccionIp(rs.getString("direccion_ip"));
        a.setFqdn(rs.getString("fqdn"));
        a.setUbicacion(rs.getString("ubicacion"));
        a.setCriticidad(rs.getString("criticidad"));

        long respId = rs.getLong("responsable_id");
        a.setResponsableId(rs.wasNull() ? null : respId);

        int provId = rs.getInt("proveedor_id");
        a.setProveedorId(rs.wasNull() ? null : provId);

        int contId = rs.getInt("contrato_id");
        a.setContratoId(rs.wasNull() ? null : contId);

        a.setActivo(rs.getBoolean("activo"));
        a.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        a.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
        return a;
    }
}
