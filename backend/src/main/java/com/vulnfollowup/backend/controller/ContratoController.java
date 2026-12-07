package com.vulnfollowup.backend.controller;

//Controlador REST para la gestion de contratos TIC y alertas de vigencia DORA (SGE)
import com.vulnfollowup.backend.dto.ContratoRequestDto;
import com.vulnfollowup.backend.dto.ContratoResponseDto;
import com.vulnfollowup.backend.servicio.ContratoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Controlador REST para contratos y acuerdos SLA con proveedores (/api/v1/contratos).
 *
 * Cumple estrictamente la arquitectura de Capas Cerradas:
 * - Solo invoca 'ContratoService' utilizando DTOs de entrada y salida.
 */
@RestController
@RequestMapping("/api/v1/contratos")
public class ContratoController {

    private final ContratoService contratoService;

    public ContratoController(ContratoService contratoService) {
        this.contratoService = contratoService;
    }

    /**
     * Lista todos los contratos TIC o filtra por proveedor ({@code GET /api/v1/contratos}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param proveedorId identificador opcional del proveedor TIC para filtrar sus contratos.
     * @return respuesta {@code 200 OK} con los {@link ContratoResponseDto} enriquecidos y su estado DORA.
     */
    @GetMapping
    public ResponseEntity<List<ContratoResponseDto>> listarContratos(
            @RequestParam(required = false) Integer proveedorId) {
        if (proveedorId != null) {
            return ResponseEntity.ok(contratoService.findByProveedorId(proveedorId));
        }
        return ResponseEntity.ok(contratoService.findAll());
    }

    /**
     * Obtiene un contrato TIC por su identificador único ({@code GET /api/v1/contratos/{id}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param id clave primaria del contrato solicitado.
     * @return respuesta {@code 200 OK} con el {@link ContratoResponseDto}, o {@code 404 Not Found} si no existe.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ContratoResponseDto> obtenerContratoPorId(@PathVariable Integer id) {
        return contratoService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Lista todos los contratos asociados a un proveedor TIC concreto ({@code GET /api/v1/contratos/proveedor/{proveedorId}}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param proveedorId identificador del proveedor TIC.
     * @return respuesta {@code 200 OK} con los contratos del proveedor.
     */
    @GetMapping("/proveedor/{proveedorId}")
    public ResponseEntity<List<ContratoResponseDto>> listarContratosPorProveedor(
            @PathVariable Integer proveedorId) {
        return ResponseEntity.ok(contratoService.findByProveedorId(proveedorId));
    }

    /**
     * Obtiene los contratos activos vencidos o próximos a vencer según normativa DORA ({@code GET /api/v1/contratos/alertas-dora}).
     * <p>
     * Acceso autorizado para {@code ADMIN}, {@code ANALYST} y {@code VIEWER}.
     * </p>
     *
     * @param dias ventana de anticipación en días para evaluar próximos vencimientos (30 por defecto).
     * @param fechaCorte fecha de referencia opcional en formato ISO ({@code YYYY-MM-DD}); si se omite usa la fecha actual.
     * @return respuesta {@code 200 OK} con los contratos que requieren atención DORA.
     */
    @GetMapping("/alertas-dora")
    public ResponseEntity<List<ContratoResponseDto>> obtenerAlertasDora(
            @RequestParam(defaultValue = "30") int dias,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte) {
        return ResponseEntity.ok(contratoService.obtenerAlertasDora(dias, fechaCorte));
    }

    /**
     * Registra un nuevo contrato TIC y evalúa sus fechas y nivel SLA ({@code POST /api/v1/contratos}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param requestDto datos validados del nuevo contrato.
     * @return respuesta {@code 201 Created} con el {@link ContratoResponseDto} generado.
     */
    @PostMapping
    public ResponseEntity<ContratoResponseDto> crearContrato(@Valid @RequestBody ContratoRequestDto requestDto) {
        ContratoResponseDto creado = contratoService.crearContrato(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Actualiza un contrato TIC existente ({@code PUT /api/v1/contratos/{id}}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param id clave primaria del contrato a modificar.
     * @param requestDto nuevos datos validados del contrato.
     * @return respuesta {@code 200 OK} con el {@link ContratoResponseDto} actualizado.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ContratoResponseDto> actualizarContrato(
            @PathVariable Integer id,
            @Valid @RequestBody ContratoRequestDto requestDto) {
        return ResponseEntity.ok(contratoService.actualizarContrato(id, requestDto));
    }

    /**
     * Desactiva lógicamente un contrato estableciendo {@code activo = false} ({@code DELETE /api/v1/contratos/{id}}).
     * <p>
     * Acceso restringido al rol {@code ADMIN}.
     * </p>
     *
     * @param id clave primaria del contrato a desactivar.
     * @return respuesta {@code 204 No Content} al completar la baja lógica.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarContrato(@PathVariable Integer id) {
        contratoService.desactivarContrato(id);
        return ResponseEntity.noContent().build();
    }
}
