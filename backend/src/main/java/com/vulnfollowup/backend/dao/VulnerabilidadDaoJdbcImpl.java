package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Vulnerabilidad;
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
 * Implementación JDBC pura de {@link VulnerabilidadDao} conectada al pool HikariCP ({@code ADR-004}).
 * <p>
 * Gestiona la consulta e inserción en el catálogo {@code vulnerabilidades} con
 * {@link PreparedStatement} y {@code RETURNING}, incluyendo sobrecargas transaccionales con {@link Connection}.
 * </p>
 */
@Repository
public class VulnerabilidadDaoJdbcImpl implements VulnerabilidadDao {

    private static final Logger log = LoggerFactory.getLogger(VulnerabilidadDaoJdbcImpl.class);

    private final DataSource dataSource;

    public VulnerabilidadDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    //Consulta base para seleccionar todas las columnas de la tabla 'vulnerabilidades'
    private static final String SQL_SELECT_BASE = """
            SELECT id, cve_id, titulo, descripcion, vector_cvss,
                   puntuacion_cvss, severidad, publicada_en, creado_en, actualizado_en
            FROM vulnerabilidades
            """;

    //Consulta completa ordenada por clave primaria ID
    private static final String SQL_FIND_ALL = SQL_SELECT_BASE + " ORDER BY id ASC";

    //Consulta por identificador primario
    private static final String SQL_FIND_BY_ID = SQL_SELECT_BASE + " WHERE id = ?";

    //Consulta por identificador CVE (insensible a mayusculas/minusculas)
    private static final String SQL_FIND_BY_CVE = SQL_SELECT_BASE + " WHERE UPPER(cve_id) = UPPER(?)";

    //Sentencia SQL para insertar una nueva vulnerabilidad y recuperar campos generados con RETURNING
    private static final String SQL_INSERT = """
            INSERT INTO vulnerabilidades (cve_id, titulo, descripcion, vector_cvss,
                                         puntuacion_cvss, severidad, publicada_en)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id, creado_en, actualizado_en
            """;

    //Sentencia SQL para actualizar una vulnerabilidad existente
    private static final String SQL_UPDATE = """
            UPDATE vulnerabilidades
            SET cve_id = ?, titulo = ?, descripcion = ?, vector_cvss = ?,
                puntuacion_cvss = ?, severidad = ?, publicada_en = ?,
                actualizado_en = CURRENT_TIMESTAMP
            WHERE id = ?
            RETURNING actualizado_en
            """;

  // Sentencia SQL idempotente para importaciones por lotes (actualiza si cve_id ya existe)
    private static final String SQL_UPSERT = """
            INSERT INTO vulnerabilidades (cve_id, titulo, descripcion, vector_cvss,
                                          puntuacion_cvss, severidad, publicada_en)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (cve_id) DO UPDATE SET
                titulo = EXCLUDED.titulo,
                descripcion = EXCLUDED.descripcion,
                vector_cvss = EXCLUDED.vector_cvss,
                puntuacion_cvss = EXCLUDED.puntuacion_cvss,
                severidad = EXCLUDED.severidad,
                publicada_en = EXCLUDED.publicada_en,
                actualizado_en = CURRENT_TIMESTAMP
            RETURNING id, creado_en, actualizado_en
            """;



    @Override
    public List<Vulnerabilidad> findAll() {
        List<Vulnerabilidad> lista = new ArrayList<>();
        //try-with-resources: asegura el cierre automatico de la conexion y del ResultSet
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                lista.add(mapearVulnerabilidad(rs));
            }
        } catch (SQLException e) {
            log.error("Error SQL al consultar el catalogo de vulnerabilidades", e);
            throw new RuntimeException("Error al consultar vulnerabilidades", e);
        }
        return lista;
    }

    @Override
    public Optional<Vulnerabilidad> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_ID)) {

            pstmt.setLong(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearVulnerabilidad(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar vulnerabilidad por ID: {}", id, e);
            throw new RuntimeException("Error al buscar vulnerabilidad por ID", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Vulnerabilidad> findByCve(String cve) {
        if (cve == null || cve.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SQL_FIND_BY_CVE)) {

            pstmt.setString(1, cve.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearVulnerabilidad(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Error SQL al buscar vulnerabilidad por CVE: {}", cve, e);
            throw new RuntimeException("Error al buscar vulnerabilidad por CVE", e);
        }
        return Optional.empty();
    }

    @Override
    public Vulnerabilidad save(Vulnerabilidad vulnerabilidad) {
        if (vulnerabilidad == null) {
            throw new IllegalArgumentException("La vulnerabilidad a persistir no puede ser nula");
        }

        try (Connection conn = dataSource.getConnection()) {
            //Caso 1: Si no tiene ID asignado, se ejecuta un INSERT
            if (vulnerabilidad.getId() == null) {
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_INSERT)) {
                    pstmt.setString(1, vulnerabilidad.getCveId());
                    pstmt.setString(2, vulnerabilidad.getTitulo());
                    pstmt.setString(3, vulnerabilidad.getDescripcion());
                    pstmt.setString(4, vulnerabilidad.getVectorCvss());
                    pstmt.setDouble(5, vulnerabilidad.getPuntuacionCvss());
                    pstmt.setString(6, vulnerabilidad.getSeveridad());

                    if (vulnerabilidad.getPublicadaEn() != null) {
                        pstmt.setDate(7, Date.valueOf(vulnerabilidad.getPublicadaEn()));
                    } else {
                        pstmt.setDate(7, null);
                    }

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            vulnerabilidad.setId(rs.getLong("id"));
                            vulnerabilidad.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                            vulnerabilidad.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            } else {
                //Caso 2: Si ya tiene ID, se ejecuta un UPDATE
                try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPDATE)) {
                    pstmt.setString(1, vulnerabilidad.getCveId());
                    pstmt.setString(2, vulnerabilidad.getTitulo());
                    pstmt.setString(3, vulnerabilidad.getDescripcion());
                    pstmt.setString(4, vulnerabilidad.getVectorCvss());
                    pstmt.setDouble(5, vulnerabilidad.getPuntuacionCvss());
                    pstmt.setString(6, vulnerabilidad.getSeveridad());

                    if (vulnerabilidad.getPublicadaEn() != null) {
                        pstmt.setDate(7, Date.valueOf(vulnerabilidad.getPublicadaEn()));
                    } else {
                        pstmt.setDate(7, null);
                    }

                    pstmt.setLong(8, vulnerabilidad.getId());

                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            vulnerabilidad.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                        }
                    }
                }
            }
            return vulnerabilidad;
        } catch (SQLException e) {
            log.error("Error SQL al guardar vulnerabilidad: {}", vulnerabilidad, e);
            throw new RuntimeException("Error al guardar vulnerabilidad en base de datos", e);
        }
    }
    @Override
    public Vulnerabilidad upsert(Vulnerabilidad vulnerabilidad, Connection conn) throws SQLException {
        // Usa la Connection compartida sin cerrarla para permitir commit/rollback atómico en el servicio
        try (PreparedStatement pstmt = conn.prepareStatement(SQL_UPSERT)) {
            pstmt.setString(1, vulnerabilidad.getCveId());
            pstmt.setString(2, vulnerabilidad.getTitulo());
            pstmt.setString(3, vulnerabilidad.getDescripcion());
            pstmt.setString(4, vulnerabilidad.getVectorCvss());
            pstmt.setDouble(5, vulnerabilidad.getPuntuacionCvss());
            pstmt.setString(6, vulnerabilidad.getSeveridad());
            pstmt.setObject(7, vulnerabilidad.getPublicadaEn(), Types.DATE);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    vulnerabilidad.setId(rs.getLong("id"));
                    vulnerabilidad.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
                    vulnerabilidad.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
                }
            }
        }
        return vulnerabilidad;
    }


    //metodo auxiliar que transforma una fila del ResultSet en un objeto Vulnerabilidad
    private Vulnerabilidad mapearVulnerabilidad(ResultSet rs) throws SQLException {
        Vulnerabilidad v = new Vulnerabilidad();
        v.setId(rs.getLong("id"));
        v.setCveId(rs.getString("cve_id"));
        v.setTitulo(rs.getString("titulo"));
        v.setDescripcion(rs.getString("descripcion"));
        v.setVectorCvss(rs.getString("vector_cvss"));
        v.setPuntuacionCvss(rs.getDouble("puntuacion_cvss"));
        v.setSeveridad(rs.getString("severidad"));

        Date pubDate = rs.getDate("publicada_en");
        if (pubDate != null) {
            v.setPublicadaEn(pubDate.toLocalDate());
        }

        v.setCreadoEn(rs.getObject("creado_en", OffsetDateTime.class));
        v.setActualizadoEn(rs.getObject("actualizado_en", OffsetDateTime.class));
        return v;
    }
}

