package com.vulnfollowup.backend.dto;

import com.vulnfollowup.backend.modelo.Usuario;

/**
 * DTO inmutable de salida seguro para representar a un usuario autenticado sin exponer {@code passwordHash}.
 *
 * @param id identificador primario del usuario en PostgreSQL.
 * @param nombreUsuario nombre corto visible en la interfaz y trazas de auditoría.
 * @param email correo electrónico único del usuario.
 * @param activo indica si la cuenta está habilitada para operar.
 * @param rol rol asignado al usuario ({@code ADMIN}, {@code ANALYST} o {@code VIEWER}).
 */
public record UsuarioResponseDto(
        Long id,
        String nombreUsuario,
        String email,
        boolean activo,
        String rol
) {

    /**
     * Convierte una entidad {@link Usuario} recuperada de base de datos en su DTO seguro de respuesta.
     *
     * @param usuario entidad de dominio obtenida desde PostgreSQL.
     * @return instancia {@link UsuarioResponseDto} sin hash de contraseña.
     */
    public static UsuarioResponseDto desdeModelo(Usuario usuario) {
        return new UsuarioResponseDto(
                usuario.getId(),
                usuario.getNombreUsuario(),
                usuario.getEmail(),
                usuario.isActivo(),
                usuario.getRol()
        );
    }
}
