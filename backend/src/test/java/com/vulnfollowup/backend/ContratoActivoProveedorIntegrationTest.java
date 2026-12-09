package com.vulnfollowup.backend;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.ActivoDaoJdbcImpl;
import com.vulnfollowup.backend.dao.ContratoDao;
import com.vulnfollowup.backend.dao.ContratoDaoJdbcImpl;
import com.vulnfollowup.backend.dao.ProveedorDao;
import com.vulnfollowup.backend.dao.ProveedorDaoJdbcImpl;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dao.UsuarioDaoJdbcImpl;
import com.vulnfollowup.backend.dto.ActivoDto;
import com.vulnfollowup.backend.dto.ContratoRequestDto;
import com.vulnfollowup.backend.dto.ContratoResponseDto;
import com.vulnfollowup.backend.dto.ProveedorDto;
import com.vulnfollowup.backend.modelo.Contrato;
import com.vulnfollowup.backend.modelo.Proveedor;
import com.vulnfollowup.backend.servicio.ActivoService;
import com.vulnfollowup.backend.servicio.ContratoService;
import com.vulnfollowup.backend.servicio.ProveedorService;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias y de integración CRUD para {@link ContratoService} (reglas DORA),
 * {@link ActivoService} y {@link ProveedorService}.
 * Las pruebas de integración real en BD usan {@link Assumptions} para ejecutarse cuando Docker PostgreSQL está activo.
 */
class ContratoActivoProveedorIntegrationTest {

    /**
     * Comprueba que la creación de contratos rechace fechas incoherentes ({@code 400 Bad Request}),
     * proveedores inexistentes ({@code 404 Not Found}) y códigos duplicados ({@code 409 Conflict}),
     * además de clasificar alertas DORA como {@code VENCIDO} y {@code PROXIMO_A_VENCER}.
     */
    @Test
    void contratoValidaFechasDuplicidadYAlertasDora() {
        ContratoDao contratoDao = mock(ContratoDao.class);
        ProveedorDao proveedorDao = mock(ProveedorDao.class);
        ContratoService service = new ContratoService(contratoDao, proveedorDao);

        // 1. Coherencia de fechas: fechaFin < fechaInicio -> 400 BAD_REQUEST
        ContratoRequestDto fechasInvalidas = new ContratoRequestDto(
                1, "CTR-TEST-01", "Desc",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 5, 1), "24x7", true);
        ResponseStatusException exFechas = assertThrows(ResponseStatusException.class,
                () -> service.crearContrato(fechasInvalidas));
        assertEquals(HttpStatus.BAD_REQUEST, exFechas.getStatusCode());

        // 2. Proveedor inexistente -> 404 NOT_FOUND
        ContratoRequestDto provInexistente = new ContratoRequestDto(
                999, "CTR-TEST-02", "Desc",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "24x7", true);
        when(proveedorDao.findById(999)).thenReturn(Optional.empty());
        ResponseStatusException exProv = assertThrows(ResponseStatusException.class,
                () -> service.crearContrato(provInexistente));
        assertEquals(HttpStatus.NOT_FOUND, exProv.getStatusCode());

        // 3. Codigo de referencia duplicado -> 409 CONFLICT
        Proveedor prov = new Proveedor("HostingSur S.L.", "B-98765432", "c@hs.es", null, "ALTA");
        prov.setId(1);
        when(proveedorDao.findById(1)).thenReturn(Optional.of(prov));
        Contrato existente = new Contrato(1, "CTR-DUP-01", "Ya existe", LocalDate.now(), null, null);
        existente.setId(5);
        when(contratoDao.findByCodigoReferencia("CTR-DUP-01")).thenReturn(Optional.of(existente));

        ContratoRequestDto duplicado = new ContratoRequestDto(
                1, "ctr-dup-01", "Otro", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1), "24x7", true);
        ResponseStatusException exDup = assertThrows(ResponseStatusException.class,
                () -> service.crearContrato(duplicado));
        assertEquals(HttpStatus.CONFLICT, exDup.getStatusCode());

        // 4. Alertas DORA: VENCIDO + PROXIMO_A_VENCER
        LocalDate corte = LocalDate.of(2026, 11, 22);
        Contrato vencido = new Contrato(1, "CTR-VENC", "Vencido", LocalDate.of(2024, 1, 1), LocalDate.of(2026, 2, 28), "8x5");
        vencido.setId(2);
        Contrato proximo = new Contrato(1, "CTR-PROX", "Proximo", LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 10), "24x7");
        proximo.setId(3);

        when(contratoDao.findVencidos(corte)).thenReturn(List.of(vencido));
        when(contratoDao.findProximosAVencer(corte, corte.plusDays(30))).thenReturn(List.of(proximo));

        List<ContratoResponseDto> alertas = service.obtenerAlertasDora(30, corte);
        assertEquals(2, alertas.size());
        assertEquals("VENCIDO", alertas.get(0).estadoDora());
        assertEquals("PROXIMO_A_VENCER", alertas.get(1).estadoDora());
    }

    /**
     * Verifica que {@link ActivoService} rechace direcciones IP literales inválidas ({@code 400 Bad Request})
     * y que {@link ProveedorService} bloquee códigos CIF/NIF duplicados ({@code 409 Conflict}).
     */
    @Test
    void activoYProveedorValidanIpEmailYUnicidad() {
        ActivoDao activoDao = mock(ActivoDao.class);
        UsuarioDao usuarioDao = mock(UsuarioDao.class);
        ProveedorDao proveedorDao = mock(ProveedorDao.class);
        ContratoDao contratoDao = mock(ContratoDao.class);

        ActivoService activoService = new ActivoService(activoDao, usuarioDao, proveedorDao, contratoDao);
        ProveedorService proveedorService = new ProveedorService(proveedorDao);

        // IP invalida -> 400 BAD_REQUEST
        ActivoDto ipMala = new ActivoDto(
                null, "Servidor Test", null, "SERVIDOR", "999.999.1.1",
                null, null, null, null, null, null, null, null, null);
        ResponseStatusException exIp = assertThrows(ResponseStatusException.class,
                () -> activoService.crearActivo(ipMala));
        assertEquals(HttpStatus.BAD_REQUEST, exIp.getStatusCode());

        // CIF/NIF duplicado -> 409 CONFLICT
        Proveedor provExistente = new Proveedor("Prov", "B-11111111", "a@b.es", null, "MEDIA");
        provExistente.setId(8);
        when(proveedorDao.findByNombre("Otro Prov")).thenReturn(Optional.empty());
        when(proveedorDao.findByCifNif("B-11111111")).thenReturn(Optional.of(provExistente));

        ProveedorDto provDup = new ProveedorDto(
                null, "Otro Prov", "b-11111111", null, null, "ALTA", null, null, null);
        ResponseStatusException exCif = assertThrows(ResponseStatusException.class,
                () -> proveedorService.crearProveedor(provDup));
        assertEquals(HttpStatus.CONFLICT, exCif.getStatusCode());
    }

    /**
     * Ejecuta un ciclo CRUD real contra PostgreSQL validando la detección de contratos vencidos DORA,
     * el constructor compacto {@code activo = true} por defecto, la baja lógica y la limpieza temporal.
     *
     * @throws Exception si falla la conexión o la limpieza SQL contra PostgreSQL.
     */
    @Test
    void crudRealPostgreSqlYDeteccionContratoVencidoDora() throws Exception {
        Optional<HikariDataSource> optDs = PostgresTestSupport.tryCreateDataSource();
        Assumptions.assumeTrue(optDs.isPresent(),
                "PostgreSQL en Docker no disponible: se omite la prueba CRUD real en BD.");

        try (HikariDataSource ds = optDs.get()) {
            ProveedorDaoJdbcImpl proveedorDao = new ProveedorDaoJdbcImpl(ds);
            ContratoDaoJdbcImpl contratoDao = new ContratoDaoJdbcImpl(ds);
            ActivoDaoJdbcImpl activoDao = new ActivoDaoJdbcImpl(ds);
            UsuarioDaoJdbcImpl usuarioDao = new UsuarioDaoJdbcImpl(ds);

            ProveedorService proveedorService = new ProveedorService(proveedorDao);
            ContratoService contratoService = new ContratoService(contratoDao, proveedorDao);
            ActivoService activoService = new ActivoService(activoDao, usuarioDao, proveedorDao, contratoDao);

            String sufijo = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            Integer provId = null;
            Integer ctrId = null;
            Long actId = null;

            try {
                // 1. Verificar deteccion del contrato vencido S002 (CloudSecure Iberia S.A., fecha_fin 2026-02-28)
                List<ContratoResponseDto> alertasDora = contratoService.obtenerAlertasDora(30, LocalDate.of(2026, 11, 22));
                assertTrue(alertasDora.stream().anyMatch(c ->
                        "CTR-2024-CSEC-002".equals(c.codigoReferencia()) && "VENCIDO".equals(c.estadoDora())));

                // 2. Crear Proveedor -> Contrato -> Activo temporales (activo=null debe asumir true en compact constructor)
                ProveedorDto provReq = new ProveedorDto(
                        null, "Proveedor Test " + sufijo, "B-99" + sufijo,
                        "test@prov-vuln.es", null, "ALTA", null, null, null);
                assertTrue(provReq.activo());
                ProveedorDto provCreado = proveedorService.crearProveedor(provReq);
                provId = provCreado.id();

                ContratoRequestDto ctrReq = new ContratoRequestDto(
                        provId, "CTR-T-" + sufijo, "SLA Test",
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 15), "24x7", true);
                ContratoResponseDto ctrCreado = contratoService.crearContrato(ctrReq);
                ctrId = ctrCreado.id();

                ActivoDto actReq = new ActivoDto(
                        null, "Activo Test " + sufijo, "ACT-T-" + sufijo, "SERVICIO_CLOUD",
                        "10.50.0.10", null, null, "ALTA", null, provId, ctrId, null, null, null);
                assertTrue(actReq.activo());
                ActivoDto actCreado = activoService.crearActivo(actReq);
                actId = actCreado.id();

                // 3. Desactivacion logica en los 3 recursos y verificacion en PostgreSQL
                activoService.desactivarActivo(actId);
                contratoService.desactivarContrato(ctrId);
                proveedorService.desactivarProveedor(provId);

                assertFalse(activoService.findById(actId).orElseThrow().activo());
                assertFalse(contratoService.findById(ctrId).orElseThrow().activo());
                assertFalse(proveedorService.findById(provId).orElseThrow().activo());
            } finally {
                try (Connection cleanConn = ds.getConnection()) {
                    if (actId != null) {
                        try (PreparedStatement ps = cleanConn.prepareStatement("DELETE FROM activos WHERE id = ?")) {
                            ps.setLong(1, actId);
                            ps.executeUpdate();
                        }
                    }
                    if (ctrId != null) {
                        try (PreparedStatement ps = cleanConn.prepareStatement("DELETE FROM contratos WHERE id = ?")) {
                            ps.setInt(1, ctrId);
                            ps.executeUpdate();
                        }
                    }
                    if (provId != null) {
                        try (PreparedStatement ps = cleanConn.prepareStatement("DELETE FROM proveedores WHERE id = ?")) {
                            ps.setInt(1, provId);
                            ps.executeUpdate();
                        }
                    }
                }
            }
        }
    }
}
