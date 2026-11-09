package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.conexion.DatabaseConnection;
import com.vulnfollowup.backend.modelo.Proveedor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class ProveedorDaoJdbcImpl implements ProveedorDao {

    private static final Logger log = LoggerFactory.getLogger(ProveedorDaoJdbcImpl.class);

    private static final String SQL_FIND_ALL = """
            SELECT id, nombre, cif_nif, email_contacto, telefono_contacto, criticidad,
                   activo, creado_en, actualizado_en
            FROM proveedores
            ORDER BY id ASC
            """;

    private static final String SQL_FIND_BY_ID = """
            SELECT id, nombre, cif_nif, email_contacto, telefono_contacto, criticidad,
                   activo, creado_en, actualizado_en
            FROM proveedores
            WHERE id = ?
            """;

    private static final String SQL_FIND_BY_CIF_NIF = """
            SELECT id, nombre, cif_nif, email_contacto, telefono_contacto, criticidad,
                   activo, creado_en, actualizado_en
            FROM proveedores
            WHERE cif_nif = ?
            """;

    private static final String SQL_INSERT = """
            INSERT INTO proveedores (nombre, cif_nif, email_contacto, telefono_contacto, criticidad, activo)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    private static final String SQL_UPDATE = """
            UPDATE proveedores
            SET nombre = ?, cif_nif = ?, email_contacto = ?, telefono_contacto = ?,
                criticidad = ?, activo = ?, actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING actualizado_en
            """;

    @Override
    public List<Proveedor> findAll() {
        List<Proveedor> lista = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearProveedor(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al obtener la lista completa de proveedores", e);
            throw new RuntimeException("Error en consulta de proveedores", e);
        }
        return lista;
    }

    @Override
    public Optional<Proveedor> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearProveedor(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar proveedor por ID: {}", id, e);
            throw new RuntimeException("Error al buscar proveedor por ID", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Proveedor> findByCifNif(String cifNif) {
        if (cifNif == null || cifNif.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_CIF_NIF)) {

            pstmt.setString(1, cifNif);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearProveedor(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar proveedor por CIF/NIF: {}", cifNif, e);
            throw new RuntimeException("Error al buscar proveedor por CIF/NIF", e);
        }
        return Optional.empty();
    }

    @Override
    public Proveedor save(Proveedor proveedor) {
        if (proveedor == null) {
            throw new IllegalArgumentException("El proveedor a persistir no puede ser nulo");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (proveedor.getId() == null) {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                    pstmt.setString(1, proveedor.getNombre());
                    pstmt.setString(2, proveedor.getCifNif());
                    pstmt.setString(3, proveedor.getEmailContacto());
                    pstmt.setString(4, proveedor.getTelefonoContacto());
                    pstmt.setString(5, proveedor.getCriticidad());
                    pstmt.setBoolean(6, proveedor.isActivo());

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            proveedor.setId(rs.getInt("id"));
                            proveedor.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                            proveedor.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            } else {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                    pstmt.setString(1, proveedor.getNombre());
                    pstmt.setString(2, proveedor.getCifNif());
                    pstmt.setString(3, proveedor.getEmailContacto());
                    pstmt.setString(4, proveedor.getTelefonoContacto());
                    pstmt.setString(5, proveedor.getCriticidad());
                    pstmt.setBoolean(6, proveedor.isActivo());
                    pstmt.setInt(7, proveedor.getId());

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            proveedor.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            }
            return proveedor;
        } catch (SQLException e) {
            log.error("Error SQL al guardar proveedor: {}", proveedor, e);
            throw new RuntimeException("Error al guardar proveedor", e);
        }
    }

    private Proveedor mapearProveedor(ResultSet rs) throws SQLException {
        Proveedor p = new Proveedor();
        p.setId(rs.getInt("id"));
        p.setNombre(rs.getString("nombre"));
        p.setCifNif(rs.getString("cif_nif"));
        p.setEmailContacto(rs.getString("email_contacto"));
        p.setTelefonoContacto(rs.getString("telefono_contacto"));
        p.setCriticidad(rs.getString("criticidad"));
        p.setActivo(rs.getBoolean("activo"));
        p.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        p.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
        return p;
    }
}
