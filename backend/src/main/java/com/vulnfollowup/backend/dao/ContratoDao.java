package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Contrato;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Contrato} (SGE / DORA) sobre JDBC puro ({@code ADR-004}).
 * Soporta consulta de contratos TIC y evaluación de alertas por vencimiento DORA.
 */
public interface ContratoDao {

    /**
     * Obtiene el listado completo de contratos ordenados por identificador.
     *
     * @return lista completa de contratos registrados.
     */
    List<Contrato> findAll();

    /**
     * Busca un contrato por su identificador primario.
     *
     * @param id identificador del contrato.
     * @return {@link Optional} con el contrato encontrado, o vacío si no existe.
     */
    Optional<Contrato> findById(Integer id);

    /**
     * Busca un contrato por su código único de referencia (insensible a mayúsculas).
     *
     * @param codigoReferencia código de referencia del contrato.
     * @return {@link Optional} con el contrato coincidente, o vacío si no existe.
     */
    Optional<Contrato> findByCodigoReferencia(String codigoReferencia);

    /**
     * Obtiene todos los contratos vinculados a un proveedor TIC concreto.
     *
     * @param proveedorId identificador del proveedor TIC.
     * @return listado de contratos del proveedor.
     */
    List<Contrato> findByProveedorId(Integer proveedorId);

    /**
     * Devuelve los contratos activos cuya {@code fecha_fin} es estrictamente anterior a {@code fechaCorte} (alerta DORA).
     *
     * @param fechaCorte fecha de referencia para considerar el contrato vencido.
     * @return lista de contratos activos vencidos.
     */
    List<Contrato> findVencidos(LocalDate fechaCorte);

    /**
     * Devuelve los contratos activos cuya {@code fecha_fin} vence dentro del intervalo inclusivo {@code [desde, hasta]}.
     *
     * @param desde fecha inicial de la ventana de alerta.
     * @param hasta fecha límite de la ventana de alerta.
     * @return lista de contratos activos próximos a vencer.
     */
    List<Contrato> findProximosAVencer(LocalDate desde, LocalDate hasta);

    /**
     * Persiste un nuevo contrato ({@code INSERT}) o actualiza uno existente ({@code UPDATE}).
     *
     * @param contrato entidad de contrato a guardar.
     * @return contrato persistido con ID y marcas temporales actualizadas.
     */
    Contrato save(Contrato contrato);

    /**
     * Desactiva lógicamente un contrato estableciendo {@code activo = FALSE}.
     *
     * @param id identificador del contrato a desactivar.
     * @return {@code true} si existía el contrato y fue desactivado.
     */
    boolean desactivar(Integer id);
}
