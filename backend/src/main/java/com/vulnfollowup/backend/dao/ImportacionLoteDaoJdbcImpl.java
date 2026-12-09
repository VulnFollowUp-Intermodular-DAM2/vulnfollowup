package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.ImportacionLote;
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
 * Implementación JDBC pura de {@link ImportacionLoteDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Registra lotes de importación masiva en {@code importaciones_lote} mediante {@link PreparedStatement}
 * y actualiza sus contadores finales e incidencias con sobrecargas que permiten participar en
 * conexiones transaccionales explícitas.
 * </p>
 */
@Repository
public class ImportacionLoteDaoJdbcImpl implements ImportacionLoteDao {

    private static final Logger log = LoggerFactory.getLogger(ImportacionLoteDaoJdbcImpl.class);

    private static final String SQL_SELECT_BASE = """
            SELECT id, nombre_fichero, total_registros, registros_exito, registros_error,
                   estado, detalles_error, ejecutado_por, iniciado_en, finalizado_en
            FROM importaciones_lote
            """;

    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY iniciado_en DESC, id DESC";

    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";

    private static final String SQL_INSERT = """
            INSERT INTO importaciones_lote (nombre_fichero, ejecutado_por, estado)
            VALUES (?, ?, ?)
            RETURNING id, iniciado_en
            """;

    private static final String SQL_UPDATE_RESULTADO = """
            UPDATE importaciones_lote
            SET total_registros = ?,
                registros_exito = ?,
                registros_error = ?,
                estado = ?,
                detalles_error = ?,
                finalizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING finalizado_en
            """;

    private final DataSource dataSource;

    public ImportacionLoteDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public ImportacionLote crear(ImportacionLote lote) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {

            pstmt.setString(1, lote.getNombreFichero());
            pstmt.setObject(2, lote.getEjecutadoPor(), Types.BIGINT);
            pstmt.setString(3, lote.getEstado());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    lote.setId(rs.getLong("id"));
                    lote.setIniciadoEn(rs.getObject("iniciado_en", OffsetDateTime.class));
                }
            }
            return lote;
        } catch (SQLException e) {
            log.error("Error SQL al crear el registro de importación para '{}'", lote.getNombreFichero(), e);
            throw new RuntimeException("Error al registrar el inicio del lote de importación", e);
        }
    }

    @Override
    public void actualizarResultado(ImportacionLote lote) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE_RESULTADO)) {

            pstmt.setInt(1, lote.getTotalRegistros());
            pstmt.setInt(2, lote.getRegistrosExito());
            pstmt.setInt(3, lote.getRegistrosError());
            pstmt.setString(4, lote.getEstado());
            pstmt.setObject(5, lote.getDetallesError(), Types.VARCHAR);
            pstmt.setLong(6, lote.getId());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    lote.setFinalizadoEn(rs.getObject("finalizado_en", OffsetDateTime.class));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al actualizar el resultado del lote ID {}", lote.getId(), e);
            throw new RuntimeException("Error al actualizar el resultado del lote de importación", e);
        }
    }

    @Override
    public List<ImportacionLote> findAll() {
        List<ImportacionLote> lotes = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lotes.add(mapearLote(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar el historial de importaciones", e);
            throw new RuntimeException("Error al consultar el historial de importaciones", e);
        }
        return lotes;
    }

    @Override
    public Optional<ImportacionLote> findById(Long id) {
        return Optional.ofNullable(id).flatMap(this::buscarPorIdEnBd);
    }

    private Optional<ImportacionLote> buscarPorIdEnBd(Long id) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? Optional.of(mapearLote(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar lote de importación ID {}", id, e);
            throw new RuntimeException("Error al buscar el lote de importación", e);
        }
    }

    private ImportacionLote mapearLote(ResultSet rs) throws SQLException {
        var lote = new ImportacionLote();
        lote.setId(rs.getLong("id"));
        lote.setNombreFichero(rs.getString("nombre_fichero"));
        lote.setTotalRegistros(rs.getInt("total_registros"));
        lote.setRegistrosExito(rs.getInt("registros_exito"));
        lote.setRegistrosError(rs.getInt("registros_error"));
        lote.setEstado(rs.getString("estado"));
        lote.setDetallesError(rs.getString("detalles_error"));
        lote.setEjecutadoPor(rs.getObject("ejecutado_por", Long.class));
        lote.setIniciadoEn(rs.getObject("iniciado_en", OffsetDateTime.class));
        lote.setFinalizadoEn(rs.getObject("finalizado_en", OffsetDateTime.class));
        return lote;
    }
}
