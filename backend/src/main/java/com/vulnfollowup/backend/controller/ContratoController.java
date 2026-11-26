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

    //Endpoint GET /api/v1/contratos: lista todos los contratos o filtra opcionalmente por '?proveedorId='
    @GetMapping
    public ResponseEntity<List<ContratoResponseDto>> listarContratos(
            @RequestParam(required = false) Integer proveedorId) {
        if (proveedorId != null) {
            return ResponseEntity.ok(contratoService.findByProveedorId(proveedorId));
        }
        return ResponseEntity.ok(contratoService.findAll());
    }

    //Endpoint GET /api/v1/contratos/{id}: consulta un contrato concreto por su ID
    @GetMapping("/{id}")
    public ResponseEntity<ContratoResponseDto> obtenerContratoPorId(@PathVariable Integer id) {
        return contratoService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    //Endpoint GET /api/v1/contratos/proveedor/{proveedorId}: lista contratos de un proveedor TIC
    @GetMapping("/proveedor/{proveedorId}")
    public ResponseEntity<List<ContratoResponseDto>> listarContratosPorProveedor(
            @PathVariable Integer proveedorId) {
        return ResponseEntity.ok(contratoService.findByProveedorId(proveedorId));
    }

    //Endpoint GET /api/v1/contratos/alertas-dora: contratos activos vencidos o proximos a vencer
    @GetMapping("/alertas-dora")
    public ResponseEntity<List<ContratoResponseDto>> obtenerAlertasDora(
            @RequestParam(defaultValue = "30") int dias,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte) {
        return ResponseEntity.ok(contratoService.obtenerAlertasDora(dias, fechaCorte));
    }

    //Endpoint POST /api/v1/contratos: registra un nuevo contrato TIC (201 Created)
    @PostMapping
    public ResponseEntity<ContratoResponseDto> crearContrato(@Valid @RequestBody ContratoRequestDto requestDto) {
        ContratoResponseDto creado = contratoService.crearContrato(requestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    //Endpoint PUT /api/v1/contratos/{id}: actualiza un contrato existente (200 OK)
    @PutMapping("/{id}")
    public ResponseEntity<ContratoResponseDto> actualizarContrato(
            @PathVariable Integer id,
            @Valid @RequestBody ContratoRequestDto requestDto) {
        return ResponseEntity.ok(contratoService.actualizarContrato(id, requestDto));
    }

    //Endpoint DELETE /api/v1/contratos/{id}: desactivacion logica (activo = false, 204 No Content)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarContrato(@PathVariable Integer id) {
        contratoService.desactivarContrato(id);
        return ResponseEntity.noContent().build();
    }
}
