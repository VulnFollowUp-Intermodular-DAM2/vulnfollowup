package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Proveedor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JDBC pura de {@link ProveedorDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Administra la persistencia de proveedores TIC en la tabla {@code proveedores} mediante
 * {@link PreparedStatement}, {@link ResultSet} y cláusulas {@code RETURNING}.
 * </p>
 */
@Repository
public class ProveedorDaoJdbcImpl implements ProveedorDao {

    private static final Logger log = LoggerFactory.getLogger(ProveedorDaoJdbcImpl.class);

    private final DataSource dataSource;

    public ProveedorDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Definimos la consulta SQL para recuperar todos los proveedores ordenados por su identificador
    private static final String SQL_FIND_ALL = """
            SELECT id, nombre, cif_nif, email_contacto, telefono_contacto, criticidad,
                   activo, creado_en, actualizado_en
            FROM proveedores
            ORDER BY id ASC
            """;

    //Consulta para buscar un proveedor concreto por su clave primaria ID
    private static final String SQL_FIND_BY_ID = """
            SELECT id, nombre, cif_nif, email_contacto, telefono_contacto, criticidad,
                   activo, creado_en, actualizado_en
            FROM proveedores
            WHERE id = ?
            """;

    //Consulta para buscar un proveedor por su nombre comercial (insensible a mayusculas)
    private static final String SQL_FIND_BY_NOMBRE = """
            SELECT id, nombre, cif_nif, email_contacto, telefono_contacto, criticidad,
                   activo, creado_en, actualizado_en
            FROM proveedores
            WHERE UPPER(nombre) = UPPER(?)
            """;

    //Consulta para buscar un proveedor por su codigo fiscal CIF/NIF (insensible a mayusculas)
    private static final String SQL_FIND_BY_CIF_NIF = """
            SELECT id, nombre, cif_nif, email_contacto, telefono_contacto, criticidad,
                   activo, creado_en, actualizado_en
            FROM proveedores
            WHERE UPPER(cif_nif) = UPPER(?)
            """;

    //Sentencia SQL para desactivar logicamente un proveedor sin violar restricciones de contratos
    private static final String SQL_DESACTIVAR = """
            UPDATE proveedores
            SET activo = FALSE, actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    //Sentencia SQL para insertar un nuevo proveedor y recuperar id y timestamps mediante RETURNING
    private static final String SQL_INSERT = """
            INSERT INTO proveedores (nombre, cif_nif, email_contacto, telefono_contacto, criticidad, activo)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    //Sentencia SQL para actualizar un proveedor existente y refrescar 'actualizado_en'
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
        //try-with-resources: cierra automaticamente la conexion y los recursos JDBC al terminar
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            //Recorremos cada fila devuelta por PostgreSQL y la transformamos en un objeto Java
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
        //Validacion previa: si el id es nulo no consultamos la BBDD
        if (id == null) {
            return Optional.empty();
        }
        //try-with-resources: conexion y preparedStatement protegidos
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            //Rellenamos el ? numero 1 con el ID solicitado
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
    public Optional<Proveedor> findByNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_NOMBRE)) {

            pstmt.setString(1, nombre.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearProveedor(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar proveedor por nombre: {}", nombre, e);
            throw new RuntimeException("Error al buscar proveedor por nombre", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Proveedor> findByCifNif(String cifNif) {
        //Validacion previa del parametro de busqueda
        if (cifNif == null || cifNif.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_CIF_NIF)) {

            //Rellenamos el ? numero 1 con el CIF/NIF
            pstmt.setString(1, cifNif.trim());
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

        try (Connection conn = dataSource.getConnection()) {
            //Caso 1: Si no tiene ID asignado, se trata de una insercion (INSERT)
            if (proveedor.getId() == null) {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                    pstmt.setString(1, proveedor.getNombre());
                    pstmt.setString(2, proveedor.getCifNif());
                    pstmt.setString(3, proveedor.getEmailContacto());
                    pstmt.setString(4, proveedor.getTelefonoContacto());
                    pstmt.setString(5, proveedor.getCriticidad());
                    pstmt.setBoolean(6, proveedor.isActivo());

                    //Ejecutamos y recuperamos el ID generado por PostgreSQL
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            proveedor.setId(rs.getInt("id"));
                            proveedor.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                            proveedor.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            } else {
                //Caso 2: Si ya tiene ID, ejecutamos una actualizacion (UPDATE)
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
            log.error("Error SQL al desactivar proveedor con ID: {}", id, e);
            throw new RuntimeException("Error al desactivar proveedor", e);
        }
    }

    //metodo auxiliar que transforma una fila del ResultSet en un objeto proveedor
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
