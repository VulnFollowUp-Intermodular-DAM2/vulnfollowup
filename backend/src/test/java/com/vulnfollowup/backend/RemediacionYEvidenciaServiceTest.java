package com.vulnfollowup.backend;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.EvidenciaDao;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.RemediacionDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dto.EvidenciaRequestDto;
import com.vulnfollowup.backend.dto.EvidenciaResponseDto;
import com.vulnfollowup.backend.dto.RemediacionResponseDto;
import com.vulnfollowup.backend.modelo.Evidencia;
import com.vulnfollowup.backend.modelo.Hallazgo;
import com.vulnfollowup.backend.modelo.Remediacion;
import com.vulnfollowup.backend.modelo.Usuario;
import com.vulnfollowup.backend.servicio.EvidenciaService;
import com.vulnfollowup.backend.servicio.HallazgoService;
import com.vulnfollowup.backend.servicio.RemediacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de reglas de negocio para {@link RemediacionService} (doble verificación)
 * y {@link EvidenciaService} (cálculo SHA-256 de 64 caracteres hexadecimales y saneamiento).
 */
class RemediacionYEvidenciaServiceTest {

    private DataSource dataSource;
    private Connection conn;
    private RemediacionDao remediacionDao;
    private HallazgoDao hallazgoDao;
    private UsuarioDao usuarioDao;
    private EvidenciaDao evidenciaDao;
    private HallazgoService hallazgoService;
    private RemediacionService remediacionService;
    private EvidenciaService evidenciaService;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = mock(DataSource.class);
        conn = mock(Connection.class);
        remediacionDao = mock(RemediacionDao.class);
        hallazgoDao = mock(HallazgoDao.class);
        usuarioDao = mock(UsuarioDao.class);
        evidenciaDao = mock(EvidenciaDao.class);
        ActivoDao activoDao = mock(ActivoDao.class);
        VulnerabilidadDao vulnerabilidadDao = mock(VulnerabilidadDao.class);

        when(dataSource.getConnection()).thenReturn(conn);
        when(conn.getAutoCommit()).thenReturn(true);

        hallazgoService = new HallazgoService(dataSource, hallazgoDao, activoDao, vulnerabilidadDao);
        remediacionService = new RemediacionService(dataSource, remediacionDao, hallazgoDao, usuarioDao, hallazgoService);
        evidenciaService = new EvidenciaService(evidenciaDao, hallazgoDao, remediacionDao, usuarioDao);
    }

    /**
     * Comprueba que {@link EvidenciaService#calcularSha256(byte[])} produzca siempre un hash
     * hexadecimal válido de exactamente 64 caracteres tanto en arreglos vacíos como con contenido UTF-8.
     */
    @Test
    void calcularSha256SiempreGenera64CaracteresHexadecimalesValidos() {
        String hashVacio = evidenciaService.calcularSha256(new byte[0]);
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", hashVacio);
        assertEquals(64, hashVacio.length());
        assertTrue(hashVacio.matches("^[a-fA-F0-9]{64}$"));

        String hashTexto = evidenciaService.calcularSha256("evidencia-dora-v1".getBytes(StandardCharsets.UTF_8));
        assertEquals(64, hashTexto.length());
        assertTrue(hashTexto.matches("^[a-fA-F0-9]{64}$"));
    }

    /**
     * Verifica que {@link EvidenciaService#registrarEvidencia} decodifique Base64, calcule el SHA-256 real
     * y sanee rutas maliciosas con secuencias {@code ../} para evitar Path Traversal.
     */
    @Test
    void registrarEvidenciaCalculaSha256RealYSaneaPathTraversal() {
        Hallazgo hallazgo = new Hallazgo();
        hallazgo.setId(1L);
        when(hallazgoDao.findById(1L)).thenReturn(Optional.of(hallazgo));

        Usuario analyst = new Usuario("analyst_sec", "analyst@vulnfollowup.local", "h", "ANALYST");
        analyst.setId(2L);
        analyst.setActivo(true);
        when(usuarioDao.findById(2L)).thenReturn(Optional.of(analyst));

        when(evidenciaDao.save(any(Evidencia.class))).thenAnswer(inv -> {
            Evidencia ev = inv.getArgument(0);
            ev.setId(50L);
            return ev;
        });

        EvidenciaRequestDto req = new EvidenciaRequestDto(
                1L,
                null,
                "../../secretos/log_parche.txt",
                "text/plain",
                null,
                null,
                Base64.getEncoder().encodeToString("OK parche aplicado".getBytes(StandardCharsets.UTF_8)),
                null,
                2L
        );

        EvidenciaResponseDto resp = evidenciaService.registrarEvidencia(req);

        assertEquals(50L, resp.id());
        assertEquals("log_parche.txt", resp.nombreFichero());
        assertEquals(18L, resp.tamanoBytes());
        assertEquals(64, resp.hashSha256().length());
        assertTrue(resp.hashSha256().matches("^[a-fA-F0-9]{64}$"));
        assertEquals("analyst_sec", resp.subidoPorNombre());
    }

    /**
     * Valida que un usuario con rol {@code VIEWER} reciba {@code 403 Forbidden} al intentar
     * ejecutar la doble verificación de una remediación.
     */
    @Test
    void verificarRemediacionRechazaViewerCon403() {
        Usuario viewer = new Usuario("viewer_sec", "viewer@vulnfollowup.local", "h", "VIEWER");
        viewer.setId(3L);
        viewer.setActivo(true);
        when(usuarioDao.findById(3L)).thenReturn(Optional.of(viewer));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> remediacionService.verificarRemediacion(10L, 3L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    /**
     * Comprueba el principio de segregación de funciones rechazando con {@code 409 Conflict}
     * que el mismo técnico que aplicó la remediación intente autoverificarla.
     *
     * @throws Exception si falla la simulación JDBC del test.
     */
    @Test
    void verificarRemediacionRechazaMismoTecnicoCon409() throws Exception {
        Usuario analyst = new Usuario("analyst_sec", "analyst@vulnfollowup.local", "h", "ANALYST");
        analyst.setId(2L);
        analyst.setActivo(true);
        when(usuarioDao.findById(2L)).thenReturn(Optional.of(analyst));

        Remediacion rem = new Remediacion(1L, "Parche aplicado", LocalDate.now(), 2L);
        rem.setId(10L);
        rem.setVerificado(false);
        when(remediacionDao.findById(conn, 10L)).thenReturn(Optional.of(rem));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> remediacionService.verificarRemediacion(10L, 2L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    /**
     * Verifica que un segundo usuario autorizado ({@code ADMIN}) complete la doble verificación,
     * confirme la transacción JDBC y transicione el hallazgo asociado a estado {@code RESUELTO}.
     *
     * @throws Exception si falla el mock de conexión o DAO JDBC.
     */
    @Test
    void verificarRemediacionPorSegundoAdminPasaHallazgoAResuelto() throws Exception {
        Usuario admin = new Usuario("admin_sec", "admin@vulnfollowup.local", "h", "ADMIN");
        admin.setId(1L);
        admin.setActivo(true);
        when(usuarioDao.findById(1L)).thenReturn(Optional.of(admin));

        Usuario analyst = new Usuario("analyst_sec", "analyst@vulnfollowup.local", "h", "ANALYST");
        analyst.setId(2L);
        analyst.setActivo(true);
        when(usuarioDao.findById(2L)).thenReturn(Optional.of(analyst));

        Remediacion rem = new Remediacion(1L, "Parche aplicado", LocalDate.now(), 2L);
        rem.setId(10L);
        rem.setVerificado(false);
        when(remediacionDao.findById(conn, 10L)).thenReturn(Optional.of(rem));
        when(remediacionDao.save(eq(conn), any(Remediacion.class))).thenAnswer(inv -> inv.getArgument(1));

        Hallazgo hallazgoEnRemediacion = new Hallazgo();
        hallazgoEnRemediacion.setId(1L);
        hallazgoEnRemediacion.setEstado("EN_REMEDIACION");
        when(hallazgoDao.findById(conn, 1L)).thenReturn(Optional.of(hallazgoEnRemediacion));
        when(hallazgoDao.actualizarEstado(conn, 1L, "RESUELTO")).thenReturn(true);

        RemediacionResponseDto resp = remediacionService.verificarRemediacion(10L, 1L);

        assertTrue(resp.verificado());
        assertEquals(1L, resp.verificadoPor());
        assertEquals("admin_sec", resp.verificadoPorNombre());
        assertEquals("RESUELTO", resp.hallazgoEstado());
        assertNotNull(resp.verificadoEn());
        verify(conn).commit();
    }
}
