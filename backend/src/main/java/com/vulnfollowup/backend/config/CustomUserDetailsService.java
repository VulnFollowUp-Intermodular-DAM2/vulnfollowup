package com.vulnfollowup.backend.config;

import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.modelo.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Implementación de {@link UserDetailsService} para Spring Security basada en {@link UsuarioDao}.
 * Carga las credenciales BCrypt, estado activo y rol RBAC ({@code ROLE_ADMIN}, {@code ROLE_ANALYST},
 * {@code ROLE_VIEWER}) directamente desde PostgreSQL a partir del correo electrónico.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioDao usuarioDao;

    public CustomUserDetailsService(UsuarioDao usuarioDao) {this.usuarioDao = usuarioDao;
    }

    /**
     * Localiza el usuario en PostgreSQL normalizando su correo electrónico y construye el {@link UserDetails}.
     *
     * @param username correo electrónico enviado en la cabecera HTTP Basic.
     * @return detalles de seguridad del usuario con su hash BCrypt, estado activo y autoridad {@code ROLE_*}.
     * @throws UsernameNotFoundException si el correo es vacío, no existe en BD o no tiene rol asignado.
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        return Optional.ofNullable(username)
            .map(String::trim)
            .map(email->email.toLowerCase(Locale.ROOT))
            .filter(email -> !email.isBlank())
            .flatMap(usuarioDao::findByEmail)
            .map(this::toUserDetails)
            .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));

    }

    private UserDetails toUserDetails(Usuario usuario){
        List<GrantedAuthority> authorities = Optional.ofNullable(usuario.getRol())
            .filter(rol-> !rol.isBlank())
            .map(this::toGrantedAuthority)
            .map(List::of)
            .orElseThrow(() -> new UsernameNotFoundException("Credenciales inválidas"));

        return User.withUsername(usuario.getEmail())
            .password(usuario.getPasswordHash())
            .disabled(!usuario.isActivo())
            .authorities(authorities)
            .build();
    }

    private GrantedAuthority toGrantedAuthority(String rol){
        String normalizado = rol.trim().toUpperCase(Locale.ROOT);
        String conPrefijo = normalizado.startsWith("ROLE_") ? normalizado : "ROLE_" + normalizado;
        return new SimpleGrantedAuthority(conPrefijo);

    }


}
