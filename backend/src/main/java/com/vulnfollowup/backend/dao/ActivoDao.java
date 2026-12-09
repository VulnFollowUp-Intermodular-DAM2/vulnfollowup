package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Activo;

import java.util.List;
import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Activo} sobre JDBC puro y {@code PreparedStatement} ({@code ADR-004}).
 * Gestiona el inventario de activos tecnológicos y su baja lógica ({@code activo = FALSE}).
 */
public interface ActivoDao {

    /**
     * Obtiene la lista completa de activos registrados en PostgreSQL.
     *
     * @return listado de activos ordenados por identificador.
     */
    List<Activo> findAll();

    /**
     * Busca un activo por su clave primaria autoincremental.
     *
     * @param id identificador del activo.
     * @return {@link Optional} con el activo encontrado, o vacío si no existe.
     */
    Optional<Activo> findById(Long id);

    /**
     * Busca un activo por su código único de inventario.
     *
     * @param codigoInventario código único del activo (p. ej. {@code ACT-PAY-001}).
     * @return {@link Optional} con el activo coincidente, o vacío si no existe.
     */
    Optional<Activo> findByCodigoInventario(String codigoInventario);

    /**
     * Filtra activos por su nivel de criticidad ({@code BAJA}, {@code MEDIA}, {@code ALTA}, {@code CRITICA}).
     *
     * @param criticidad nivel de criticidad normalizado.
     * @return listado de activos que coinciden con la criticidad indicada.
     */
    List<Activo> findByCriticidad(String criticidad);

    /**
     * Persiste un nuevo activo ({@code INSERT}) o actualiza sus datos ({@code UPDATE}).
     *
     * @param activo entidad a persistir o actualizar.
     * @return entidad persistida con clave primaria y marcas temporales actualizadas.
     */
    Activo save(Activo activo);

    /**
     * Desactiva lógicamente un activo estableciendo {@code activo = FALSE} para preservar su historial.
     *
     * @param id identificador del activo a dar de baja lógica.
     * @return {@code true} si existía el registro y se actualizó correctamente.
     */
    boolean desactivar(Long id);
}
