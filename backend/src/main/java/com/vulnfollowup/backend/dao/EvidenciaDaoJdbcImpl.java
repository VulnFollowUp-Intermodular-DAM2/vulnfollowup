package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Evidencia;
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
 * Implementación JDBC pura de {@link EvidenciaDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Persiste y consulta metadatos de evidencias digitales (hash SHA-256, tipo MIME, ruta y tamaño)
 * sobre la tabla {@code evidencias} mediante {@link PreparedStatement} y {@code RETURNING}.
 * </p>
 */
@Repository
public class EvidenciaDaoJdbcImpl implements EvidenciaDao {

    private static final Logger log = LoggerFactory.getLogger(EvidenciaDaoJdbcImpl.class);

    private final DataSource dataSource;

    public EvidenciaDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private static final String SQL_SELECT_BASE = """
            SELECT id, hallazgo_id, remediacion_id, nombre_fichero, hash_sha256,
                   tipo_mime, ruta_almacenamiento, tamano_bytes, subido_por, subido_en
            FROM evidencias
            """;

    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY id ASC";
    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";
    private static final String SQL_FIND_BY_HALLAZGO = SQL_SELECT_BASE + " WHERE hallazgo_id = ? ORDER BY id ASC";
    private static final String SQL_FIND_BY_REMEDIACION = SQL_SELECT_BASE + " WHERE remediacion_id = ? ORDER BY id ASC";

    private static final String SQL_INSERT = """
            INSERT INTO evidencias (hallazgo_id, remediacion_id, nombre_fichero, hash_sha256,
                                    tipo_mime, ruta_almacenamiento, tamano_bytes, subido_por)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, subido_en
            """;

    private static final String SQL_UPDATE = """
            UPDATE evidencias
            SET hallazgo_id = ?, remediacion_id = ?, nombre_fichero = ?, hash_sha256 = ?,
                tipo_mime = ?, ruta_almacenamiento = ?, tamano_bytes = ?, subido_por = ?
            WHERE id = ?
            RETURNING subido_en
            """;

    @Override
    public List<Evidencia> findAll() {
        List<Evidencia> lista = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearEvidencia(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar el listado de evidencias", e);
            throw new RuntimeException("Error al consultar evidencias", e);
        }
        return lista;
    }

    @Override
    public Optional<Evidencia> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearEvidencia(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar evidencia por ID: {}", id, e);
            throw new RuntimeException("Error al buscar evidencia por ID", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Evidencia> findByHallazgoId(Long hallazgoId) {
        return findListByForeignKey(SQL_FIND_BY_HALLAZGO, hallazgoId, "hallazgo");
    }

    @Override
    public List<Evidencia> findByRemediacionId(Long remediacionId) {
        return findListByForeignKey(SQL_FIND_BY_REMEDIACION, remediacionId, "remediacion");
    }

    private List<Evidencia> findListByForeignKey(String sql, Long fkId, String etiqueta) {
        List<Evidencia> lista = new ArrayList<>();
        if (fkId == null) {
            return lista;
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, fkId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearEvidencia(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar evidencias por {} ID: {}", etiqueta, fkId, e);
            throw new RuntimeException("Error al consultar evidencias por " + etiqueta, e);
        }
        return lista;
    }

    @Override
    public Evidencia save(Evidencia evidencia) {
        if (evidencia == null) {
            throw new IllegalArgumentException("La evidencia a persistir no puede ser nula");
        }
        try (Connection conn = dataSource.getConnection()) {
            if (evidencia.getId() == null) {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                    setPstmtParametros(pstmt, evidencia);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            evidencia.setId(rs.getLong("id"));
                            evidencia.setSubidoEn(rs.getObject("subido_en", OffsetDateTime.class));
                        }
                    }
                }
            } else {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                    setPstmtParametros(pstmt, evidencia);
                    pstmt.setLong(9, evidencia.getId());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            evidencia.setSubidoEn(rs.getObject("subido_en", OffsetDateTime.class));
                        }
                    }
                }
            }
            return evidencia;
        } catch (SQLException e) {
            log.error("Error SQL al guardar evidencia: {}", evidencia, e);
            throw new RuntimeException("Error al guardar evidencia en base de datos: " + e.getMessage(), e);
        }
    }

    //metodo auxiliar para asignar parametros gestionando nulos en remediacion_id y subido_por
    private void setPstmtParametros(PreparedStatement pstmt, Evidencia ev) throws SQLException {
        pstmt.setLong(1, ev.getHallazgoId());

        if (ev.getRemediacionId() != null) {
            pstmt.setLong(2, ev.getRemediacionId());
        } else {
            pstmt.setNull(2, Types.BIGINT);
        }

        pstmt.setString(3, ev.getNombreFichero());
        pstmt.setString(4, ev.getHashSha256());
        pstmt.setString(5, ev.getTipoMime());
        pstmt.setString(6, ev.getRutaAlmacenamiento());
        pstmt.setLong(7, ev.getTamanoBytes());

        if (ev.getSubidoPor() != null) {
            pstmt.setLong(8, ev.getSubidoPor());
        } else {
            pstmt.setNull(8, Types.BIGINT);
        }
    }

    //metodo auxiliar que transforma una fila del ResultSet en un objeto Evidencia
    private Evidencia mapearEvidencia(ResultSet rs) throws SQLException {
        Evidencia ev = new Evidencia();
        ev.setId(rs.getLong("id"));
        ev.setHallazgoId(rs.getLong("hallazgo_id"));

        long remId = rs.getLong("remediacion_id");
        ev.setRemediacionId(rs.wasNull() ? null : remId);

        ev.setNombreFichero(rs.getString("nombre_fichero"));
        ev.setHashSha256(rs.getString("hash_sha256"));
        ev.setTipoMime(rs.getString("tipo_mime"));
        ev.setRutaAlmacenamiento(rs.getString("ruta_almacenamiento"));
        ev.setTamanoBytes(rs.getLong("tamano_bytes"));

        long subidoPor = rs.getLong("subido_por");
        ev.setSubidoPor(rs.wasNull() ? null : subidoPor);

        ev.setSubidoEn(rs.getObject("subido_en", OffsetDateTime.class));
        return ev;
    }
}
