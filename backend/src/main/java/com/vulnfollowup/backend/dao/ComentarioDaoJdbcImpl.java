package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Comentario;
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
 * Implementación JDBC pura de {@link ComentarioDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Ejecuta consultas parametrizadas con {@link PreparedStatement} y {@code RETURNING} sobre
 * la tabla {@code comentarios}, ordenando cronológicamente los comentarios por hallazgo.
 * </p>
 */
@Repository
public class ComentarioDaoJdbcImpl implements ComentarioDao {

    private static final Logger log = LoggerFactory.getLogger(ComentarioDaoJdbcImpl.class);

    private final DataSource dataSource;

    public ComentarioDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static final String SQL_SELECT_BASE = """
            SELECT id, hallazgo_id, usuario_id, contenido, creado_en
            FROM comentarios
            """;

    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY creado_en ASC, id ASC";
    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";
    private static final String SQL_FIND_BY_HALLAZGO = SQL_SELECT_BASE + " WHERE hallazgo_id = ? ORDER BY creado_en ASC, id ASC";

    private static final String SQL_INSERT = """
            INSERT INTO comentarios (hallazgo_id, usuario_id, contenido)
            VALUES (?, ?, ?)
            RETURNING id, creado_en
            """;

    private static final String SQL_UPDATE = """
            UPDATE comentarios
            SET hallazgo_id = ?, usuario_id = ?, contenido = ?
            WHERE id = ?
            RETURNING creado_en
            """;

    @Override
    public List<Comentario> findAll() {
        List<Comentario> lista = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearComentario(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar el listado de comentarios", e);
            throw new RuntimeException("Error al consultar comentarios", e);
        }
        return lista;
    }

    @Override
    public Optional<Comentario> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearComentario(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar comentario por ID: {}", id, e);
            throw new RuntimeException("Error al buscar comentario por ID", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Comentario> findByHallazgoId(Long hallazgoId) {
        List<Comentario> lista = new ArrayList<>();
        if (hallazgoId == null) {
            return lista;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_HALLAZGO)) {

            pstmt.setLong(1, hallazgoId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearComentario(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar comentarios del hallazgo ID: {}", hallazgoId, e);
            throw new RuntimeException("Error al consultar comentarios por hallazgo", e);
        }
        return lista;
    }

    @Override
    public Comentario save(Comentario comentario) {
        if (comentario == null) {
            throw new IllegalArgumentException("El comentario a persistir no puede ser nulo");
        }
        try (Connection conn = dataSource.getConnection()) {
            if (comentario.getId() == null) {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                    pstmt.setLong(1, comentario.getHallazgoId());
                    if (comentario.getUsuarioId() != null) {
                        pstmt.setLong(2, comentario.getUsuarioId());
                    } else {
                        pstmt.setNull(2, Types.BIGINT);
                    }
                    pstmt.setString(3, comentario.getContenido());

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            comentario.setId(rs.getLong("id"));
                            comentario.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                        }
                    }
                }
            } else {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                    pstmt.setLong(1, comentario.getHallazgoId());
                    if (comentario.getUsuarioId() != null) {
                        pstmt.setLong(2, comentario.getUsuarioId());
                    } else {
                        pstmt.setNull(2, Types.BIGINT);
                    }
                    pstmt.setString(3, comentario.getContenido());
                    pstmt.setLong(4, comentario.getId());

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            comentario.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                        }
                    }
                }
            }
            return comentario;
        } catch (SQLException e) {
            log.error("Error SQL al guardar comentario: {}", comentario, e);
            throw new RuntimeException("Error al guardar comentario en base de datos: " + e.getMessage(), e);
        }
    }

    //metodo auxiliar que transforma una fila del ResultSet en un objeto Comentario
    private Comentario mapearComentario(ResultSet rs) throws SQLException {
        Comentario c = new Comentario();
        c.setId(rs.getLong("id"));
        c.setHallazgoId(rs.getLong("hallazgo_id"));

        long usuarioId = rs.getLong("usuario_id");
        c.setUsuarioId(rs.wasNull() ? null : usuarioId);

        c.setContenido(rs.getString("contenido"));
        c.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        return c;
    }
}
