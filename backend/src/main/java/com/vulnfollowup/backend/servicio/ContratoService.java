package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.ContratoDao;
import com.vulnfollowup.backend.dao.ProveedorDao;
import com.vulnfollowup.backend.dto.ContratoRequestDto;
import com.vulnfollowup.backend.dto.ContratoResponseDto;
import com.vulnfollowup.backend.modelo.Contrato;
import com.vulnfollowup.backend.modelo.Proveedor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Servicio de negocio para la gestion de contratos TIC y control de vigencia DORA (SGE).
 * Valida existencia de proveedor, coherencia de fechas, unicidad de codigo contractual
 * y calcula alertas de contratos vencidos o proximos a vencer.
 */
@Service
public class ContratoService {

    private static final int DIAS_ANTICIPACION_DEFECTO = 30;

    private final ContratoDao contratoDao;
    private final ProveedorDao proveedorDao;

    public ContratoService(ContratoDao contratoDao, ProveedorDao proveedorDao) {
        this.contratoDao = contratoDao;
        this.proveedorDao = proveedorDao;
    }

    //Lista todos los contratos enriquecidos con el nombre del proveedor y su estado DORA actual
    public List<ContratoResponseDto> findAll() {
        LocalDate hoy = LocalDate.now();
        return contratoDao.findAll().stream()
                .map(c -> enriquecerDto(c, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO)))
                .toList();
    }

    //Busca un contrato por su identificador primario
    public Optional<ContratoResponseDto> findById(Integer id) {
        LocalDate hoy = LocalDate.now();
        return contratoDao.findById(id)
                .map(c -> enriquecerDto(c, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO)));
    }

    //Lista todos los contratos de un proveedor concreto verificando previamente su existencia
    public List<ContratoResponseDto> findByProveedorId(Integer proveedorId) {
        if (proveedorId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del proveedor es obligatorio.");
        }
        Proveedor proveedor = proveedorDao.findById(proveedorId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El proveedor con ID " + proveedorId + " no existe."));

        LocalDate hoy = LocalDate.now();
        LocalDate limiteProximo = hoy.plusDays(DIAS_ANTICIPACION_DEFECTO);
        return contratoDao.findByProveedorId(proveedorId).stream()
                .map(c -> ContratoResponseDto.fromEntityEnriched(
                        c, proveedor.getNombre(), calcularEstadoDora(c, hoy, limiteProximo)))
                .toList();
    }

    /**
     * Regla de negocio DORA: recupera contratos activos vencidos antes de fechaCorte
     * y contratos proximos a vencer dentro de [fechaCorte, fechaCorte + diasAnticipacion].
     */
    public List<ContratoResponseDto> obtenerAlertasDora(int diasAnticipacion, LocalDate fechaCorte) {
        if (diasAnticipacion < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El numero de dias de anticipacion no puede ser negativo.");
        }
        LocalDate corte = (fechaCorte != null) ? fechaCorte : LocalDate.now();
        LocalDate limiteProximo = corte.plusDays(diasAnticipacion);

        Map<Integer, Contrato> combinados = new LinkedHashMap<>();
        for (Contrato vencido : contratoDao.findVencidos(corte)) {
            combinados.put(vencido.getId(), vencido);
        }
        for (Contrato proximo : contratoDao.findProximosAVencer(corte, limiteProximo)) {
            combinados.putIfAbsent(proximo.getId(), proximo);
        }

        List<ContratoResponseDto> resultado = new ArrayList<>();
        for (Contrato c : combinados.values()) {
            resultado.add(enriquecerDto(c, corte, limiteProximo));
        }
        return resultado;
    }

    //Registra un nuevo contrato TIC validando proveedor (404), fechas (400) y codigo unico (409)
    public ContratoResponseDto crearContrato(ContratoRequestDto dto) {
        String codigoNormalizado = validarDatosContrato(dto);

        Proveedor proveedor = proveedorDao.findById(dto.getProveedorId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El proveedor con ID " + dto.getProveedorId() + " no existe."));

        if (contratoDao.findByCodigoReferencia(codigoNormalizado).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un contrato con el codigo de referencia: " + codigoNormalizado);
        }

        Contrato contrato = new Contrato(
                dto.getProveedorId(),
                codigoNormalizado,
                dto.getDescripcion() != null ? dto.getDescripcion().trim() : null,
                dto.getFechaInicio(),
                dto.getFechaFin(),
                dto.getNivelSla() != null ? dto.getNivelSla().trim() : null
        );
        if (dto.getActivo() != null) {
            contrato.setActivo(dto.getActivo());
        }

        Contrato guardado = contratoDao.save(contrato);
        LocalDate hoy = LocalDate.now();
        return ContratoResponseDto.fromEntityEnriched(
                guardado,
                proveedor.getNombre(),
                calcularEstadoDora(guardado, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO))
        );
    }

    //Actualiza un contrato existente validando existencia (404), fechas (400) y codigo unico (409)
    public ContratoResponseDto actualizarContrato(Integer id, ContratoRequestDto dto) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del contrato es obligatorio.");
        }
        Contrato existente = contratoDao.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El contrato con ID " + id + " no existe."));

        String codigoNormalizado = validarDatosContrato(dto);

        Proveedor proveedor = proveedorDao.findById(dto.getProveedorId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El proveedor con ID " + dto.getProveedorId() + " no existe."));

        Optional<Contrato> duplicado = contratoDao.findByCodigoReferencia(codigoNormalizado);
        if (duplicado.isPresent() && !duplicado.get().getId().equals(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro contrato con el codigo de referencia: " + codigoNormalizado);
        }

        existente.setProveedorId(dto.getProveedorId());
        existente.setCodigoReferencia(codigoNormalizado);
        existente.setDescripcion(dto.getDescripcion() != null ? dto.getDescripcion().trim() : null);
        existente.setFechaInicio(dto.getFechaInicio());
        existente.setFechaFin(dto.getFechaFin());
        existente.setNivelSla(dto.getNivelSla() != null ? dto.getNivelSla().trim() : null);
        if (dto.getActivo() != null) {
            existente.setActivo(dto.getActivo());
        }

        Contrato actualizado = contratoDao.save(existente);
        LocalDate hoy = LocalDate.now();
        return ContratoResponseDto.fromEntityEnriched(
                actualizado,
                proveedor.getNombre(),
                calcularEstadoDora(actualizado, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO))
        );
    }

    //Desactivacion logica del contrato (activo = FALSE) para conservar integridad referencial
    public void desactivarContrato(Integer id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del contrato es obligatorio.");
        }
        contratoDao.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El contrato con ID " + id + " no existe."));

        boolean desactivado = contratoDao.desactivar(id);
        if (!desactivado) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se pudo desactivar el contrato con ID " + id);
        }
    }

    private String validarDatosContrato(ContratoRequestDto dto) {
        if (dto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del contrato son obligatorios.");
        }
        if (dto.getProveedorId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'proveedorId' es obligatorio.");
        }
        if (dto.getCodigoReferencia() == null || dto.getCodigoReferencia().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El codigo de referencia es obligatorio.");
        }
        if (dto.getFechaInicio() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de inicio es obligatoria.");
        }
        //Restriccion CHECK de V002: chk_contratos_fechas (fecha_fin >= fecha_inicio)
        if (dto.getFechaFin() != null && dto.getFechaFin().isBefore(dto.getFechaInicio())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha de fin (" + dto.getFechaFin() + ") no puede ser anterior a la fecha de inicio (" +
                            dto.getFechaInicio() + ").");
        }
        return dto.getCodigoReferencia().trim().toUpperCase();
    }

    private ContratoResponseDto enriquecerDto(Contrato c, LocalDate fechaCorte, LocalDate limiteProximo) {
        String proveedorNombre = proveedorDao.findById(c.getProveedorId())
                .map(Proveedor::getNombre)
                .orElse("Proveedor #" + c.getProveedorId());
        return ContratoResponseDto.fromEntityEnriched(
                c, proveedorNombre, calcularEstadoDora(c, fechaCorte, limiteProximo));
    }

    private String calcularEstadoDora(Contrato c, LocalDate fechaCorte, LocalDate limiteProximo) {
        if (!c.isActivo()) {
            return "INACTIVO";
        }
        if (c.getFechaFin() == null) {
            return "VIGENTE";
        }
        if (c.getFechaFin().isBefore(fechaCorte)) {
            return "VENCIDO";
        }
        if (!c.getFechaFin().isAfter(limiteProximo)) {
            return "PROXIMO_A_VENCER";
        }
        return "VIGENTE";
    }
}
