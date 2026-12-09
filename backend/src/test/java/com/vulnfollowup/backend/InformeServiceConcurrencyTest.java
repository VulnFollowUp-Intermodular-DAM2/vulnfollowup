package com.vulnfollowup.backend;

import com.vulnfollowup.backend.dao.ActivoDao;
import com.vulnfollowup.backend.dao.HallazgoDao;
import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dao.VulnerabilidadDao;
import com.vulnfollowup.backend.dto.InformeEstadoDto;
import com.vulnfollowup.backend.dto.InformeMetricasDto;
import com.vulnfollowup.backend.dto.InformeRequestDto;
import com.vulnfollowup.backend.modelo.Activo;
import com.vulnfollowup.backend.modelo.Hallazgo;
import com.vulnfollowup.backend.modelo.Vulnerabilidad;
import com.vulnfollowup.backend.servicio.InformeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias y de concurrencia para {@link InformeService}:
 * generación real de PDF (OpenPDF) y CSV con protección anti-CSV Injection,
 * saturación determinista de la cola acotada {@code ArrayBlockingQueue(5)} y métricas atómicas.
 */
class InformeServiceConcurrencyTest {

    private ActivoDao activoDao;
    private VulnerabilidadDao vulnerabilidadDao;
    private HallazgoDao hallazgoDao;
    private UsuarioDao usuarioDao;
    private InformeService informeService;

    @BeforeEach
    void setUp() {
        activoDao = mock(ActivoDao.class);
        vulnerabilidadDao = mock(VulnerabilidadDao.class);
        hallazgoDao = mock(HallazgoDao.class);
        usuarioDao = mock(UsuarioDao.class);

        informeService = new InformeService(activoDao, vulnerabilidadDao, hallazgoDao, usuarioDao);
        informeService.iniciarDespachador();
    }

    @AfterEach
    void tearDown() {
        informeService.detenerDespachador();
    }

    /**
     * Verifica la generación asíncrona de un informe PDF real con OpenPDF,
     * comprobando la cabecera binaria {@code %PDF-} y la actualización de métricas concurrentes.
     *
     * @throws Exception si se interrumpe la espera del trabajador asíncrono.
     */
    @Test
    void generaPdfRealConOpenPdfYActualizaMetricas() throws Exception {
        configurarDatosEjemplo("API Pagos");

        InformeEstadoDto inicial = informeService.solicitarInforme(new InformeRequestDto("PDF", null, null, null));
        assertNotNull(inicial.id());

        InformeEstadoDto finalDto = esperarFinalizacion(inicial.id());
        assertEquals("COMPLETADO", finalDto.estado());
        assertTrue(finalDto.tamanoBytes() != null && finalDto.tamanoBytes() > 100);

        InformeService.ArchivoDescarga archivo = informeService.obtenerArchivoParaDescarga(inicial.id());
        assertEquals(MediaType.APPLICATION_PDF, archivo.mediaType());
        String cabecera = new String(archivo.contenido(), 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", cabecera);

        InformeMetricasDto metricas = informeService.obtenerMetricas();
        assertEquals(1, metricas.totalSolicitados());
        assertEquals(1, metricas.completados());
        assertEquals(0, metricas.fallidos());
        assertEquals(0, metricas.rechazadosPorColaLlena());
    }

    /**
     * Comprueba que la exportación CSV neutralice prefijos de fórmulas peligrosas ({@code =}, {@code +}, etc.)
     * tanto en el título del informe como en el nombre del activo para prevenir CSV Injection (CWE-1236).
     *
     * @throws Exception si se interrumpe la espera de finalización del informe.
     */
    @Test
    void generaCsvConProteccionContraCsvInjection() throws Exception {
        configurarDatosEjemplo("=CMD|' /C calc'!A0");

        InformeEstadoDto inicial = informeService.solicitarInforme(new InformeRequestDto("CSV", "ABIERTO", null, "=1+1"));
        InformeEstadoDto finalDto = esperarFinalizacion(inicial.id());
        assertEquals("COMPLETADO", finalDto.estado());

        InformeService.ArchivoDescarga archivo = informeService.obtenerArchivoParaDescarga(inicial.id());
        String csv = new String(archivo.contenido(), StandardCharsets.UTF_8);

        assertTrue(csv.contains("# '=1+1"), "El título peligroso debe neutralizarse con comilla simple");
        assertTrue(csv.contains("'=CMD"), "El nombre de activo con fórmula debe neutralizarse frente a CWE-1236");
    }

    /**
     * Satura los workers del {@code ThreadPoolExecutor}, la cola interna con {@code CallerRunsPolicy}
     * y la cola acotada {@code ArrayBlockingQueue(5)}, validando que la petición #11 sea rechazada con
     * {@code 429 Too Many Requests} y que las 10 aceptadas concluyan sin errores al liberarse los bloqueos.
     *
     * @throws Exception si expira algún {@link CountDownLatch} o se interrumpe la ejecución.
     */
    @Test
    void saturaPoolYColaAcotadaDe5YRechazaUndecimaPeticionCon429() throws Exception {
        when(activoDao.findAll()).thenReturn(List.of());
        when(vulnerabilidadDao.findAll()).thenReturn(List.of());

        // 2 workers del pool + Hilo-Despachador (CallerRunsPolicy) = 3 hilos bloqueados ejecutando a la vez
        CountDownLatch tresHilosEjecutando = new CountDownLatch(3);
        CountDownLatch liberarHilos = new CountDownLatch(1);
        when(hallazgoDao.findAll()).thenAnswer(inv -> {
            tresHilosEjecutando.countDown();
            liberarHilos.await(5, TimeUnit.SECONDS);
            return List.of();
        });

        try {
            // 1. Primeras 5 peticiones: 2 en workers + 2 en LinkedBlockingQueue(2) + 5ª dispara CallerRunsPolicy en Hilo-Despachador
            UUID[] aceptados = new UUID[10];
            for (int i = 0; i < 5; i++) {
                aceptados[i] = informeService.solicitarInforme(new InformeRequestDto("PDF", null, null, null)).id();
            }
            assertTrue(tresHilosEjecutando.await(5, TimeUnit.SECONDS),
                    "Los 2 workers y Hilo-Despachador (CallerRunsPolicy) deben estar bloqueados en paralelo");

            // 2. Siguientes 5 peticiones (#6 a #10) llenan exactamente ArrayBlockingQueue(5)
            for (int i = 5; i < 10; i++) {
                aceptados[i] = informeService.solicitarInforme(new InformeRequestDto("PDF", null, null, null)).id();
            }

            InformeMetricasDto metricasSaturadas = informeService.obtenerMetricas();
            assertEquals(InformeService.CAPACIDAD_COLA, metricasSaturadas.enCola());
            assertEquals(3, metricasSaturadas.generandoActivos());

            // 3. La petición #11 debe ser rechazada con 429 al estar ArrayBlockingQueue(5) llena
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> informeService.solicitarInforme(new InformeRequestDto("PDF", null, null, null)));
            assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
            assertEquals(1, informeService.obtenerMetricas().rechazadosPorColaLlena());

            // 4. Liberamos los hilos y verificamos que los 10 informes aceptados terminan sin fallos
            liberarHilos.countDown();
            for (UUID id : aceptados) {
                InformeEstadoDto dto = esperarFinalizacion(id);
                assertEquals("COMPLETADO", dto.estado());
            }
            assertEquals(10, informeService.obtenerMetricas().completados());
            assertEquals(0, informeService.obtenerMetricas().fallidos());
        } finally {
            liberarHilos.countDown();
        }
    }

    private void configurarDatosEjemplo(String nombreActivo) {
        Activo activo = new Activo(nombreActivo, "ACT-TEST-01", "SERVIDOR", "10.0.0.10",
                null, "CP1", "CRITICA", null, null, null);
        activo.setId(1L);

        Vulnerabilidad vuln = new Vulnerabilidad("CVE-2024-9999", "Fallo test", "Desc",
                "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H", 9.8, "CRITICA", LocalDate.now());
        vuln.setId(10L);

        Hallazgo hallazgo = new Hallazgo(1L, 10L, "ABIERTO", "URGENTE", OffsetDateTime.now(), null, LocalDate.now());
        hallazgo.setId(100L);

        when(activoDao.findAll()).thenReturn(List.of(activo));
        when(vulnerabilidadDao.findAll()).thenReturn(List.of(vuln));
        when(hallazgoDao.findAll()).thenReturn(List.of(hallazgo));
    }

    private InformeEstadoDto esperarFinalizacion(UUID id) throws InterruptedException {
        long limite = System.currentTimeMillis() + 5_000L;
        while (System.currentTimeMillis() < limite) {
            InformeEstadoDto dto = informeService.obtenerEstado(id);
            if ("COMPLETADO".equals(dto.estado()) || "FALLIDO".equals(dto.estado())) {
                return dto;
            }
            Thread.sleep(20);
        }
        return informeService.obtenerEstado(id);
    }
}
