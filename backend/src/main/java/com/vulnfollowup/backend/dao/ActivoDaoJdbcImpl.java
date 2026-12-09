package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Activo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementación JDBC pura de {@link ActivoDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Opera mediante {@link PreparedStatement} y {@link ResultSet} sobre la tabla {@code activos},
 * convirtiendo el tipo nativo {@code INET} de PostgreSQL con {@code host(direccion_ip)} y usando
 * {@code RETURNING} e inserciones compatibles con conexiones transaccionales externas.
 * </p>
 */
@Repository
public class ActivoDaoJdbcImpl implements ActivoDao {

    private static final Logger log = LoggerFactory.getLogger(ActivoDaoJdbcImpl.class);

    private final DataSource dataSource;

    public ActivoDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Consulta base reutilizable: se utiliza host(direccion_ip) para convertir limpiamente el tipo nativo INET a texto
    private static final String SQL_SELECT_BASE = """
            SELECT id, nombre, codigo_inventario, tipo_activo,
                   host(direccion_ip) AS direccion_ip, fqdn, ubicacion, criticidad,
                   responsable_id, proveedor_id, contrato_id, activo, creado_en, actualizado_en
            FROM activos
            """;

    //Consulta para obtener todos los activos del inventario ordenados ascendentemente por ID
    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY id ASC";

    //Consulta para buscar un activo por su clave primaria ID
    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";

    //Consulta para buscar un activo por su codigo unico corporativo de inventario (insensible a mayusculas)
    private static final String SQL_FIND_BY_CODIGO = SQL_SELECT_BASE + " WHERE UPPER(codigo_inventario) = UPPER(?)";

    //Consulta para filtrar activos por su clasificacion de criticidad
    private static final String SQL_FIND_BY_CRITICIDAD = SQL_SELECT_BASE + " WHERE criticidad = ? ORDER BY id ASC";

    //Sentencia SQL para desactivar logicamente un activo conservando trazabilidad de hallazgos
    private static final String SQL_DESACTIVAR = """
            UPDATE activos
            SET activo = FALSE, actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    //Sentencia SQL para insertar un activo nuevo (usa casteo ?::inet para PostgreSQL y clausula RETURNING)
    private static final String SQL_INSERT = """
            INSERT INTO activos (nombre, codigo_inventario, tipo_activo, direccion_ip, fqdn,
                                 ubicacion, criticidad, responsable_id, proveedor_id, contrato_id, activo)
            VALUES (?, ?, ?, ?::inet, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    //Sentencia SQL para actualizar un activo existente modificando sus campos y refrescando 'actualizado_en'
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
        //try-with-resources: asegura el cierre automatico de conexion, consulta y resultado
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            //Iteramos sobre cada fila devuelta por PostgreSQL y la mapeamos a un objeto Activo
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
        //Validacion defensiva previa para evitar consultas innecesarias con ID nulo
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            //Rellenamos el ? numero 1 con el ID solicitado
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
        //Validacion del codigo de inventario
        if (codigoInventario == null || codigoInventario.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_CODIGO)) {

            //Rellenamos el parametro de busqueda
            pstmt.setString(1, codigoInventario.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearActivo(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar activo por codigo de inventario: {}", codigoInventario, e);
            throw new RuntimeException("Error al buscar activo por codigo de inventario", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Activo> findByCriticidad(String criticidad) {
        List<Activo> lista = new ArrayList<>();
        if (criticidad == null || criticidad.isBlank()) {
            return lista;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_CRITICIDAD)) {

            //Filtro por nivel de criticidad (ej. ALTA, CRITICA)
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

        try (Connection conn = dataSource.getConnection()) {
            //Caso 1: Si no tiene ID asignado, ejecutamos INSERT y recuperamos id y marcas temporales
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
                //Caso 2: Si ya tiene ID, ejecutamos UPDATE y recuperamos la fecha de actualizacion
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

    @Override
    public boolean desactivar(Long id) {
        if (id == null) {
            return false;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_DESACTIVAR)) {
            pstmt.setLong(1, id);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Error SQL al desactivar activo con ID: {}", id, e);
            throw new RuntimeException("Error al desactivar activo", e);
        }
    }

    //metodo auxiliar para setear los parametros del PreparedStatement gestionando nulos en foreign keys y direccion IP
    private void setPstmtParametros(PreparedStatement pstmt, Activo activo) throws SQLException {
        pstmt.setString(1, activo.getNombre());
        pstmt.setString(2, activo.getCodigoInventario());
        pstmt.setString(3, activo.getTipoActivo());

        //Direccion IP: si esta presente se pasa como cadena para casteo con ?::inet en PostgreSQL
        if (activo.getDireccionIp() != null && !activo.getDireccionIp().isBlank()) {
            pstmt.setString(4, activo.getDireccionIp());
        } else {
            pstmt.setString(4, null);
        }

        pstmt.setString(5, activo.getFqdn());
        pstmt.setString(6, activo.getUbicacion());
        pstmt.setString(7, activo.getCriticidad());

        //Claves foraneas: si son nulas, se utiliza setNull para no insertar ceros por defecto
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

    //metodo auxiliar que transforma una fila del ResultSet en un objeto activo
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

        //Para foreign keys usamos rs.wasNull(): evita asignar 0 cuando la columna en BBDD es NULL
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
