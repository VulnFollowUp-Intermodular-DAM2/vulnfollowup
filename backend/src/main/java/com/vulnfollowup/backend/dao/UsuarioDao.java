package com.vulnfollowup.backend.dao;

import com.vulnfollowup.backend.modelo.Usuario;

import java.util.Optional;

/**
 * Contrato DAO para la entidad {@link Usuario} sobre JDBC puro ({@code ADR-002} y {@code ADR-004}).
 * Resuelve usuarios y su rol único asignado mediante {@code usuarios JOIN usuario_rol JOIN roles}.
 */
public interface UsuarioDao {

    /**
     * Busca un usuario y su rol en PostgreSQL a partir del correo electrónico.
     *
     * @param email correo electrónico del usuario.
     * @return {@link Optional} con el usuario, su hash BCrypt y su rol si existe.
     */
    Optional<Usuario> findByEmail(String email);

    /**
     * Busca un usuario y su rol en PostgreSQL a partir de su identificador primario.
     *
     * @param id identificador del usuario.
     * @return {@link Optional} con el usuario y su rol asignado si existe.
     */
    Optional<Usuario> findById(Long id);
}
