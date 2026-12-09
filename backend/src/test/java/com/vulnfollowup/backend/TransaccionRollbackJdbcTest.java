package com.vulnfollowup.backend;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.ActivoDaoJdbcImpl;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.HallazgoDaoJdbcImpl;
import com.vulnfollowup.backend.dao.RemediacionDao;
import com.vulnfollowup.backend.dao.RemediacionDaoJdbcImpl;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dao.UsuarioDaoJdbcImpl;
import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dao.VulnerabilidadDaoJdbcImpl;
import com.vulnfollowup.backend.modelo.Hallazgo;
import com.vulnfollowup.backend.modelo.Remediacion;
import com.vulnfollowup.backend.modelo.Usuario;
import com.vulnfollowup.backend.modelo.Vulnerabilidad;
import com.vulnfollowup.backend.servicio.HallazgoService;
import com.vulnfollowup.backend.servicio.RemediacionService;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas reproducibles de atomicidad y rollback transaccional JDBC.
 * Demuestra que ante un fallo en la segunda operación multi-DAO, {@code rollback()} revierte la primera operación.
 */
class TransaccionRollbackJdbcTest {

    /**
     * Simula un fallo {@code 409 Conflict} al intentar pasar un hallazgo de {@code ABIERTO} a {@code RESUELTO}
     * durante {@link RemediacionService#verificarRemediacion}, verificando el orden exacto
     * {@code setAutoCommit(false) -> save -> rollback -> setAutoCommit(true)} sin invocar {@code commit()}.
     *
     * @throws Exception si falla la configuración de los mocks JDBC.
     */
    @Test
    void verificarRemediacionDebeHacerRollbackSiFallaTransicionDeHallazgo() throws Exception {
        // Arrange: mocks de interfaces JDBC y DAO (sin mockear clases concretas)
        DataSource dataSource = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        RemediacionDao remediacionDao = mock(RemediacionDao.class);
        HallazgoDao hallazgoDao = mock(HallazgoDao.class);
        UsuarioDao usuarioDao = mock(UsuarioDao.class);
        ActivoDao activoDao = mock(ActivoDao.class);
        VulnerabilidadDao vulnerabilidadDao = mock(VulnerabilidadDao.class);

        when(dataSource.getConnection()).thenReturn(conn);
        when(conn.getAutoCommit()).thenReturn(true);

        Usuario admin = new Usuario("admin_test", "admin_test@vuln.local", "hash", "ADMIN");
        admin.setId(1L);
        admin.setActivo(true);
        when(usuarioDao.findById(1L)).thenReturn(Optional.of(admin));

        Remediacion remPendiente = new Remediacion(20L, "Aplicar parche", LocalDate.now().plusDays(5), 2L);
        remPendiente.setId(10L);
        remPendiente.setVerificado(false);
        when(remediacionDao.findById(conn, 10L)).thenReturn(Optional.of(remPendiente));
        when(remediacionDao.save(eq(conn), any(Remediacion.class))).thenAnswer(inv -> inv.getArgument(1));

        // El hallazgo esta en ABIERTO -> intentar pasar a RESUELTO en la 2a operacion provocara 409 CONFLICT
        Hallazgo hallazgoAbierto = new Hallazgo();
        hallazgoAbierto.setId(20L);
        hallazgoAbierto.setEstado("ABIERTO");
        when(hallazgoDao.findById(conn, 20L)).thenReturn(Optional.of(hallazgoAbierto));

        HallazgoService hallazgoService = new HallazgoService(dataSource, hallazgoDao, activoDao, vulnerabilidadDao);
        RemediacionService remediacionService = new RemediacionService(
                dataSource, remediacionDao, hallazgoDao, usuarioDao, hallazgoService);

        // Act & Assert
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> remediacionService.verificarRemediacion(10L, 1L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

        InOrder orden = inOrder(conn, remediacionDao);
        orden.verify(conn).setAutoCommit(false);
        orden.verify(remediacionDao).save(eq(conn), any(Remediacion.class));
        orden.verify(conn).rollback();
        orden.verify(conn).setAutoCommit(true);

        verify(conn, never()).commit();
    }

    /**
     * Prueba real contra PostgreSQL (condicionada a disponibilidad mediante {@link Assumptions}) que verifica
     * que el fallo en la segunda operación multi-DAO revierte físicamente en BD el marcado {@code verificado = true}
     * de la remediación previa.
     *
     * @throws Exception si ocurre un error SQL inesperado durante la prueba o limpieza.
     */
    @Test
    void rollbackRealEnPostgreSqlRevierteRemediacionCuandoFallaSegundoPaso() throws Exception {
        Optional<HikariDataSource> optDs = PostgresTestSupport.tryCreateDataSource();
        Assumptions.assumeTrue(optDs.isPresent(),
                "PostgreSQL en Docker no disponible: se omite la prueba de integracion real en BD.");

        try (HikariDataSource ds = optDs.get()) {
            HallazgoDaoJdbcImpl hallazgoDao = new HallazgoDaoJdbcImpl(ds);
            RemediacionDaoJdbcImpl remediacionDao = new RemediacionDaoJdbcImpl(ds);
            UsuarioDaoJdbcImpl usuarioDao = new UsuarioDaoJdbcImpl(ds);
            ActivoDaoJdbcImpl activoDao = new ActivoDaoJdbcImpl(ds);
            VulnerabilidadDaoJdbcImpl vulnerabilidadDao = new VulnerabilidadDaoJdbcImpl(ds);

            HallazgoService hallazgoService = new HallazgoService(ds, hallazgoDao, activoDao, vulnerabilidadDao);
            RemediacionService remediacionService = new RemediacionService(
                    ds, remediacionDao, hallazgoDao, usuarioDao, hallazgoService);

            Long adminId = usuarioDao.findByEmail("admin@vulnfollowup.local")
                    .map(Usuario::getId)
                    .orElse(null);
            Long analystId = usuarioDao.findByEmail("analyst@vulnfollowup.local")
                    .map(Usuario::getId)
                    .orElse(null);
            Long activoId = activoDao.findAll().isEmpty() ? null : activoDao.findAll().getFirst().getId();

            Assumptions.assumeTrue(adminId != null && analystId != null && activoId != null,
                    "Seeds base de usuarios/activos no cargados: se omite el test de rollback real.");

            Long vulnIdTemp = null;
            Long hallazgoIdTemp = null;
            Long remediacionIdTemp = null;

            try {
                // 1. Insertar datos temporales aislados para no alterar los seeds
                String cveTemp = "VFU-TEST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
                Vulnerabilidad v = vulnerabilidadDao.save(new Vulnerabilidad(
                        cveTemp, "Prueba rollback JDBC", "Vulnerabilidad temporal de test",
                        "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N", 3.1, "BAJA", LocalDate.now()));
                vulnIdTemp = v.getId();

                Hallazgo h = new Hallazgo();
                h.setActivoId(activoId);
                h.setVulnerabilidadId(vulnIdTemp);
                h.setEstado("ABIERTO"); // Estado incompatible con paso directo a RESUELTO
                h.setPrioridad("MEDIA");
                h = hallazgoDao.save(h);
                hallazgoIdTemp = h.getId();

                Remediacion r = remediacionDao.save(new Remediacion(
                        hallazgoIdTemp, "Plan temporal para verificar rollback", LocalDate.now().plusDays(3), analystId));
                remediacionIdTemp = r.getId();

                // 2. Provocar fallo en el segundo paso de verificarRemediacion (ABIERTO -> RESUELTO prohibido)
                final Long remIdFinal = remediacionIdTemp;
                ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                        () -> remediacionService.verificarRemediacion(remIdFinal, adminId));
                assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());

                // 3. Comprobar con consultas nuevas en BD que la 1a operacion (verificado=true) fue revertida
                Remediacion remEnBd = remediacionDao.findById(remediacionIdTemp).orElseThrow();
                Hallazgo hallazgoEnBd = hallazgoDao.findById(hallazgoIdTemp).orElseThrow();

                assertFalse(remEnBd.isVerificado(), "El rollback debe mantener verificado=false en PostgreSQL");
                assertNull(remEnBd.getVerificadoPor(), "El rollback debe mantener verificado_por=null en PostgreSQL");
                assertEquals("ABIERTO", hallazgoEnBd.getEstado());
            } finally {
                // Limpieza estricta en orden inverso de FK
                try (Connection cleanConn = ds.getConnection()) {
                    if (remediacionIdTemp != null) {
                        try (PreparedStatement ps = cleanConn.prepareStatement("DELETE FROM remediaciones WHERE id = ?")) {
                            ps.setLong(1, remediacionIdTemp);
                            ps.executeUpdate();
                        }
                    }
                    if (hallazgoIdTemp != null) {
                        try (PreparedStatement ps = cleanConn.prepareStatement("DELETE FROM hallazgos WHERE id = ?")) {
                            ps.setLong(1, hallazgoIdTemp);
                            ps.executeUpdate();
                        }
                    }
                    if (vulnIdTemp != null) {
                        try (PreparedStatement ps = cleanConn.prepareStatement("DELETE FROM vulnerabilidades WHERE id = ?")) {
                            ps.setLong(1, vulnIdTemp);
                            ps.executeUpdate();
                        }
                    }
                }
            }
        }
    }
}
