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
 * Servicio de negocio para la gestión de contratos TIC y control de vigencia DORA (SGE).
 * Valida existencia de proveedor, coherencia de fechas, unicidad de código contractual
 * y calcula alertas de contratos vencidos o próximos a vencer.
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

    /**
     * Lista todos los contratos TIC enriquecidos con el nombre del proveedor y su estado DORA respecto a la fecha actual.
     *
     * @return lista completa de {@link ContratoResponseDto}.
     */
    public List<ContratoResponseDto> findAll() {
        LocalDate hoy = LocalDate.now();
        return contratoDao.findAll().stream()
                .map(c -> enriquecerDto(c, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO)))
                .toList();
    }

    /**
     * Busca un contrato TIC por su identificador primario enriqueciendo proveedor y estado DORA.
     *
     * @param id clave primaria del contrato.
     * @return {@link Optional} con el {@link ContratoResponseDto} encontrado, o vacío si no existe.
     */
    public Optional<ContratoResponseDto> findById(Integer id) {
        LocalDate hoy = LocalDate.now();
        return contratoDao.findById(id)
                .map(c -> enriquecerDto(c, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO)));
    }

    /**
     * Lista los contratos TIC asociados a un proveedor verificando antes su existencia.
     *
     * @param proveedorId identificador del proveedor TIC.
     * @return lista de {@link ContratoResponseDto} del proveedor con su estado DORA.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code proveedorId} es nulo o {@code 404 Not Found} si el proveedor no existe.
     */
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
     * Regla de negocio DORA: recupera los contratos activos vencidos antes de {@code fechaCorte}
     * y los contratos próximos a vencer dentro de la ventana {@code [fechaCorte, fechaCorte + diasAnticipacion]}.
     *
     * @param diasAnticipacion días de margen hacia adelante para detectar vencimientos próximos (no negativo).
     * @param fechaCorte fecha de referencia para evaluar vencimientos; si es {@code null} usa {@link LocalDate#now()}.
     * @return lista sin duplicados de {@link ContratoResponseDto} con estado {@code VENCIDO} o {@code PROXIMO_A_VENCER}.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code diasAnticipacion} es negativo.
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

    /**
     * Registra un nuevo contrato TIC validando existencia de proveedor, coherencia de fechas y unicidad de código.
     *
     * @param dto datos de entrada del contrato a crear.
     * @return {@link ContratoResponseDto} persistido y enriquecido.
     * @throws ResponseStatusException {@code 400 Bad Request} si faltan datos o {@code fechaFin} es anterior a {@code fechaInicio},
     *                                 {@code 404 Not Found} si el proveedor no existe, o {@code 409 Conflict} si el código ya existe.
     */
    public ContratoResponseDto crearContrato(ContratoRequestDto dto) {
        String codigoNormalizado = validarDatosContrato(dto);

        Proveedor proveedor = proveedorDao.findById(dto.proveedorId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El proveedor con ID " + dto.proveedorId() + " no existe."));

        if (contratoDao.findByCodigoReferencia(codigoNormalizado).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un contrato con el codigo de referencia: " + codigoNormalizado);
        }

        Contrato contrato = new Contrato(
                dto.proveedorId(),
                codigoNormalizado,
                dto.descripcion() != null ? dto.descripcion().trim() : null,
                dto.fechaInicio(),
                dto.fechaFin(),
                dto.nivelSla() != null ? dto.nivelSla().trim() : null
        );
        if (dto.activo() != null) {
            contrato.setActivo(dto.activo());
        }

        Contrato guardado = contratoDao.save(contrato);
        LocalDate hoy = LocalDate.now();
        return ContratoResponseDto.fromEntityEnriched(
                guardado,
                proveedor.getNombre(),
                calcularEstadoDora(guardado, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO))
        );
    }

    /**
     * Actualiza un contrato TIC existente manteniendo validaciones de fechas, proveedor y unicidad de código.
     *
     * @param id clave primaria del contrato a modificar.
     * @param dto nuevos datos del contrato.
     * @return {@link ContratoResponseDto} actualizado y enriquecido.
     * @throws ResponseStatusException {@code 400 Bad Request} por datos o fechas inválidas, {@code 404 Not Found} si el contrato o proveedor no existen,
     *                                 o {@code 409 Conflict} si el {@code codigoReferencia} ya pertenece a otro contrato.
     */
    public ContratoResponseDto actualizarContrato(Integer id, ContratoRequestDto dto) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ID del contrato es obligatorio.");
        }
        Contrato existente = contratoDao.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El contrato con ID " + id + " no existe."));

        String codigoNormalizado = validarDatosContrato(dto);

        Proveedor proveedor = proveedorDao.findById(dto.proveedorId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El proveedor con ID " + dto.proveedorId() + " no existe."));

        Optional<Contrato> duplicado = contratoDao.findByCodigoReferencia(codigoNormalizado);
        if (duplicado.isPresent() && !duplicado.get().getId().equals(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe otro contrato con el codigo de referencia: " + codigoNormalizado);
        }

        existente.setProveedorId(dto.proveedorId());
        existente.setCodigoReferencia(codigoNormalizado);
        existente.setDescripcion(dto.descripcion() != null ? dto.descripcion().trim() : null);
        existente.setFechaInicio(dto.fechaInicio());
        existente.setFechaFin(dto.fechaFin());
        existente.setNivelSla(dto.nivelSla() != null ? dto.nivelSla().trim() : null);
        if (dto.activo() != null) {
            existente.setActivo(dto.activo());
        }

        Contrato actualizado = contratoDao.save(existente);
        LocalDate hoy = LocalDate.now();
        return ContratoResponseDto.fromEntityEnriched(
                actualizado,
                proveedor.getNombre(),
                calcularEstadoDora(actualizado, hoy, hoy.plusDays(DIAS_ANTICIPACION_DEFECTO))
        );
    }

    /**
     * Desactiva lógicamente un contrato ({@code activo = FALSE}) conservando la integridad referencial histórica.
     *
     * @param id clave primaria del contrato a desactivar.
     * @throws ResponseStatusException {@code 400 Bad Request} si {@code id} es nulo o {@code 404 Not Found} si el contrato no existe.
     */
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
        if (dto.proveedorId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El campo 'proveedorId' es obligatorio.");
        }
        if (dto.codigoReferencia() == null || dto.codigoReferencia().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El codigo de referencia es obligatorio.");
        }
        if (dto.fechaInicio() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de inicio es obligatoria.");
        }
        //Restriccion CHECK de V002: chk_contratos_fechas (fecha_fin >= fecha_inicio)
        if (dto.fechaFin() != null && dto.fechaFin().isBefore(dto.fechaInicio())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La fecha de fin (" + dto.fechaFin() + ") no puede ser anterior a la fecha de inicio (" +
                            dto.fechaInicio() + ").");
        }
        return dto.codigoReferencia().trim().toUpperCase();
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
