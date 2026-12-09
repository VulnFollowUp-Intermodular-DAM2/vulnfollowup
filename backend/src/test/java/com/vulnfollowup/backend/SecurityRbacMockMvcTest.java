package com.vulnfollowup.backend;

import com.vulnfollowup.backend.config.CustomUserDetailsService;
import com.vulnfollowup.backend.config.SecurityConfig;
import com.vulnfollowup.backend.controller.ActivoController;
import com.vulnfollowup.backend.controller.AuthController;
import com.vulnfollowup.backend.controller.ComentarioController;
import com.vulnfollowup.backend.controller.ContratoController;
import com.vulnfollowup.backend.controller.EvidenciaController;
import com.vulnfollowup.backend.controller.HallazgoController;
import com.vulnfollowup.backend.controller.HealthController;
import com.vulnfollowup.backend.controller.ImportacionController;
import com.vulnfollowup.backend.controller.InformeController;
import com.vulnfollowup.backend.controller.ProveedorController;
import com.vulnfollowup.backend.controller.RemediacionController;
import com.vulnfollowup.backend.controller.VulnerabilidadController;
import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.RemediacionDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dto.HealthResponseDto;
import com.vulnfollowup.backend.dto.InformeEstadoDto;
import com.vulnfollowup.backend.dto.InformeMetricasDto;
import com.vulnfollowup.backend.dto.UsuarioResponseDto;
import com.vulnfollowup.backend.modelo.Remediacion;
import com.vulnfollowup.backend.modelo.Usuario;
import com.vulnfollowup.backend.servicio.ActivoService;
import com.vulnfollowup.backend.servicio.ComentarioService;
import com.vulnfollowup.backend.servicio.ContratoService;
import com.vulnfollowup.backend.servicio.EvidenciaService;
import com.vulnfollowup.backend.servicio.HallazgoService;
import com.vulnfollowup.backend.servicio.HealthService;
import com.vulnfollowup.backend.servicio.ImportacionLoteService;
import com.vulnfollowup.backend.servicio.InformeService;
import com.vulnfollowup.backend.servicio.ProveedorService;
import com.vulnfollowup.backend.servicio.RemediacionService;
import com.vulnfollowup.backend.servicio.UsuarioService;
import com.vulnfollowup.backend.servicio.VulnerabilidadService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas automatizadas de seguridad RBAC, autenticación HTTP Basic, CORS
 * y resolución real de identidad en servidor mediante {@link SecurityContextHolder}.
 * Se ejecutan con {@link WebMvcTest} y mocks sin requerir Docker encendido.
 */
@WebMvcTest(controllers = {
        HealthController.class,
        AuthController.class,
        ProveedorController.class,
        ContratoController.class,
        ActivoController.class,
        VulnerabilidadController.class,
        ImportacionController.class,
        HallazgoController.class,
        RemediacionController.class,
        ComentarioController.class,
        EvidenciaController.class,
        InformeController.class
})
@Import({SecurityConfig.class, CustomUserDetailsService.class})
class SecurityRbacMockMvcTest {

    private static final String PASSWORD_TEST = "ClaveSegura2026!";
    private static final String HASH_TEST = new BCryptPasswordEncoder(12).encode(PASSWORD_TEST);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioDao usuarioDao;
    @MockitoBean
    private HealthService healthService;
    @MockitoBean
    private UsuarioService usuarioService;
    @MockitoBean
    private ProveedorService proveedorService;
    @MockitoBean
    private ContratoService contratoService;
    @MockitoBean
    private ActivoService activoService;
    @MockitoBean
    private VulnerabilidadService vulnerabilidadService;
    @MockitoBean
    private ImportacionLoteService importacionLoteService;
    @MockitoBean
    private HallazgoService hallazgoService;
    @MockitoBean
    private RemediacionService remediacionService;
    @MockitoBean
    private ComentarioService comentarioService;
    @MockitoBean
    private EvidenciaService evidenciaService;
    @MockitoBean
    private InformeService informeService;

    private Usuario admin;
    private Usuario analyst;
    private Usuario viewer;
    private Usuario inactivo;

    @BeforeEach
    void setUp() {
        admin = crearUsuario(1L, "admin_sec", "admin@vulnfollowup.local", "ADMIN", true);
        analyst = crearUsuario(2L, "analyst_sec", "analyst@vulnfollowup.local", "ANALYST", true);
        viewer = crearUsuario(3L, "viewer_sec", "viewer@vulnfollowup.local", "VIEWER", true);
        inactivo = crearUsuario(4L, "inactivo_sec", "inactivo@vulnfollowup.local", "ANALYST", false);

        when(usuarioDao.findByEmail("admin@vulnfollowup.local")).thenReturn(Optional.of(admin));
        when(usuarioDao.findByEmail("analyst@vulnfollowup.local")).thenReturn(Optional.of(analyst));
        when(usuarioDao.findByEmail("viewer@vulnfollowup.local")).thenReturn(Optional.of(viewer));
        when(usuarioDao.findByEmail("inactivo@vulnfollowup.local")).thenReturn(Optional.of(inactivo));
        when(usuarioDao.findById(1L)).thenReturn(Optional.of(admin));
        when(usuarioDao.findById(2L)).thenReturn(Optional.of(analyst));

        when(healthService.checkHealth()).thenReturn(HealthResponseDto.up("vulnfollowup_dev"));
        when(activoService.findAll()).thenReturn(List.of());
        when(proveedorService.findAll()).thenReturn(List.of());
        when(informeService.obtenerMetricas()).thenReturn(new InformeMetricasDto(0, 0, 0, 0, 0, 0, 5, 0, 4, 0));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Comprueba el acceso anónimo a {@code /api/v1/health} y {@code /api/v1/auth/login}, y verifica que
     * peticiones sin credenciales, con contraseña incorrecta o de cuenta inactiva reciban {@code 401 Unauthorized}.
     *
     * @throws Exception si falla la ejecución de la petición {@link MockMvc}.
     */
    @Test
    void endpointsPublicosYRechazo401ParaAnonimoClaveErroneaEInactivo() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());

        when(usuarioService.autenticar(any())).thenReturn(Optional.of(
                new UsuarioResponseDto(2L, "analyst_sec", "analyst@vulnfollowup.local", true, "ANALYST")));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"analyst@vulnfollowup.local\",\"password\":\"ClaveSegura2026!\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/activos"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/activos")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth("analyst@vulnfollowup.local", "ClaveIncorrecta!")))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/activos")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth("inactivo@vulnfollowup.local", PASSWORD_TEST)))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Verifica que el rol {@code VIEWER} pueda consultar endpoints {@code GET} y reciba
     * {@code 403 Forbidden} en cualquier operación de escritura ({@code POST}, {@code PUT}, {@code PATCH}).
     *
     * @throws Exception si falla la ejecución de la petición {@link MockMvc}.
     */
    @Test
    void viewerSoloPuedeConsultarYRecibe403EnEscritura() throws Exception {
        String viewerAuth = basicAuth("viewer@vulnfollowup.local", PASSWORD_TEST);

        mockMvc.perform(get("/api/v1/activos").header(HttpHeaders.AUTHORIZATION, viewerAuth))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/informes/metricas").header(HttpHeaders.AUTHORIZATION, viewerAuth))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/proveedores").header(HttpHeaders.AUTHORIZATION, viewerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/hallazgos").header(HttpHeaders.AUTHORIZATION, viewerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/informes").header(HttpHeaders.AUTHORIZATION, viewerAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/activos/1").header(HttpHeaders.AUTHORIZATION, viewerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/hallazgos/1/estado").header(HttpHeaders.AUTHORIZATION, viewerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    /**
     * Comprueba que el rol {@code ANALYST} reciba {@code 403 Forbidden} en rutas exclusivas de {@code ADMIN}
     * (catálogos, proveedores, contratos e importaciones), pero sí pueda operar en flujos permitidos como {@code /api/v1/informes}.
     *
     * @throws Exception si falla la ejecución de la petición {@link MockMvc}.
     */
    @Test
    void analystNoPuedeAdministrarCatalogoNiProveedoresPeroSiOperar() throws Exception {
        String analystAuth = basicAuth("analyst@vulnfollowup.local", PASSWORD_TEST);

        // Restringido a ADMIN -> 403
        mockMvc.perform(post("/api/v1/proveedores").header(HttpHeaders.AUTHORIZATION, analystAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/proveedores/1").header(HttpHeaders.AUTHORIZATION, analystAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/contratos").header(HttpHeaders.AUTHORIZATION, analystAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/activos").header(HttpHeaders.AUTHORIZATION, analystAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/activos/1").header(HttpHeaders.AUTHORIZATION, analystAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/vulnerabilidades").header(HttpHeaders.AUTHORIZATION, analystAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/importaciones/vulnerabilidades").header(HttpHeaders.AUTHORIZATION, analystAuth))
                .andExpect(status().isForbidden());

        // Permitido a ANALYST -> pasa el filtro RBAC
        when(informeService.solicitarInforme(any())).thenReturn(new InformeEstadoDto(
                UUID.randomUUID(), "PDF", "Test", "EN_COLA", 2L, "analyst_sec",
                "informe.pdf", null, null, OffsetDateTime.now(), null));
        mockMvc.perform(post("/api/v1/informes").header(HttpHeaders.AUTHORIZATION, analystAuth))
                .andExpect(status().isAccepted());
    }

    /**
     * Verifica que {@code ADMIN} acceda a rutas administrativas y que la política {@code anyRequest().denyAll()}
     * bloquee con {@code 403 Forbidden} rutas o verbos HTTP no declarados explícitamente.
     *
     * @throws Exception si falla la ejecución de la petición {@link MockMvc}.
     */
    @Test
    void adminAccedeARutasAdministrativasYDenyAllBloqueaNoContempladas() throws Exception {
        String adminAuth = basicAuth("admin@vulnfollowup.local", PASSWORD_TEST);

        mockMvc.perform(delete("/api/v1/proveedores/1").header(HttpHeaders.AUTHORIZATION, adminAuth))
                .andExpect(status().isNoContent());

        // Rutas/métodos no declarados -> anyRequest().denyAll() => 403 incluso para ADMIN
        mockMvc.perform(delete("/api/v1/hallazgos/1").header(HttpHeaders.AUTHORIZATION, adminAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/health").header(HttpHeaders.AUTHORIZATION, adminAuth))
                .andExpect(status().isForbidden());
    }

    /**
     * Comprueba que la configuración CORS permita peticiones preflight {@code OPTIONS} desde orígenes
     * locales en cualquier puerto y rechace orígenes externos no autorizados.
     *
     * @throws Exception si falla la ejecución de la petición {@link MockMvc}.
     */
    @Test
    void corsPermitePuertosLocalesFlexiblesYRechazaOrigenExterno() throws Exception {
        mockMvc.perform(options("/api/v1/activos")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4201")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4201"));

        mockMvc.perform(options("/api/v1/activos")
                        .header(HttpHeaders.ORIGIN, "https://evil.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    /**
     * Valida el blindaje anti-suplantación en doble verificación: aunque el cliente envíe otro {@code verificadoPor},
     * {@code SecurityContextHelper} impone el usuario autenticado en sesión y bloquea con {@code 409 Conflict} la autoverificación.
     *
     * @throws Exception si falla el mock de conexión JDBC.
     */
    @Test
    void dobleVerificacionBloqueaAutoverificacionAunqueElClienteEnvieOtroId() throws Exception {
        DataSource ds = mock(DataSource.class);
        java.sql.Connection conn = mock(java.sql.Connection.class);
        when(ds.getConnection()).thenReturn(conn);
        when(conn.getAutoCommit()).thenReturn(true);

        RemediacionDao remDao = mock(RemediacionDao.class);
        HallazgoDao halDao = mock(HallazgoDao.class);
        ActivoDao actDao = mock(ActivoDao.class);
        VulnerabilidadDao vulnDao = mock(VulnerabilidadDao.class);

        Remediacion rem = new Remediacion(10L, "Plan test", null, 2L);
        rem.setId(5L);
        rem.setVerificado(false);
        when(remDao.findById(conn, 5L)).thenReturn(Optional.of(rem));

        HallazgoService halService = new HallazgoService(ds, halDao, actDao, vulnDao);
        RemediacionService realRemService = new RemediacionService(ds, remDao, halDao, usuarioDao, halService);

        // El analista 2 se autentica e intenta verificar su propia remediación pasando verificadoPor=1 (admin)
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("analyst@vulnfollowup.local", "N/A", List.of()));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> realRemService.verificarRemediacion(5L, 1L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    private static Usuario crearUsuario(Long id, String nombre, String email, String rol, boolean activo) {
        Usuario u = new Usuario(nombre, email, HASH_TEST, rol);
        u.setId(id);
        u.setActivo(activo);
        return u;
    }

    private static String basicAuth(String email, String password) {
        String token = Base64.getEncoder().encodeToString((email + ":" + password).getBytes(StandardCharsets.UTF_8));
        return "Basic " + token;
    }
}
