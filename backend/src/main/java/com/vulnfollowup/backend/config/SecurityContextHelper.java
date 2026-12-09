package com.vulnfollowup.backend.config;

import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.modelo.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Optional;

/**
 * Utilidad centralizada para obtener el identificador del usuario autenticado
 * a partir del {@link SecurityContextHolder} de Spring Security.
 * <p>
 * Evita la suplantación de identidad en operaciones con trazabilidad o segregación de funciones
 * (importaciones, remediaciones, doble verificación, comentarios y evidencias), ignorando
 * cualquier identificador enviado por el cliente cuando existe una petición HTTP autenticada.
 * </p>
 */
public final class SecurityContextHelper {

    private SecurityContextHelper() {
    }

    /**
     * Resuelve el identificador en PostgreSQL del usuario autenticado en la petición actual.
     * <p>
     * Si existe una autenticación real (distinta de {@link AnonymousAuthenticationToken}),
     * consulta {@link UsuarioDao#findByEmail(String)}, valida que la cuenta esté activa y devuelve
     * su {@code id}, ignorando {@code fallbackId}. Si no hay contexto de seguridad activo
     * (por ejemplo, en pruebas unitarias invocadas directamente sin capa web), devuelve {@code fallbackId}.
     * </p>
     *
     * @param usuarioDao DAO de usuarios usado para resolver el identificador real desde el email autenticado.
     * @param fallbackId identificador de respaldo empleado únicamente cuando no existe contexto HTTP autenticado.
     * @return identificador real del usuario autenticado, o {@code fallbackId} fuera de contexto HTTP.
     * @throws ResponseStatusException con estado {@code 401 Unauthorized} si el usuario autenticado no existe o está inactivo.
     */
    public static Long resolveAuthenticatedUserId(UsuarioDao usuarioDao, Long fallbackId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return fallbackId;
        }

        if (usuarioDao == null) {
            throw new IllegalArgumentException("UsuarioDao no puede ser nulo cuando existe un usuario autenticado.");
        }

        String email = Optional.ofNullable(authentication.getName())
                .map(String::trim)
                .map(e -> e.toLowerCase(Locale.ROOT))
                .filter(e -> !e.isBlank())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Credenciales de usuario autenticado inválidas."));

        return usuarioDao.findByEmail(email)
                .filter(Usuario::isActivo)
                .map(Usuario::getId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario autenticado no válido o inactivo."));
    }
}
