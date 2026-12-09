package com.vulnfollowup.backend.servicio;

import com.vulnfollowup.backend.dao.UsuarioDao;
import com.vulnfollowup.backend.dto.LoginRequestDto;
import com.vulnfollowup.backend.dto.UsuarioResponseDto;
import com.vulnfollowup.backend.modelo.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;


/**
 * Capa de lógica de negocio para la gestión, autenticación BCrypt y comprobación de roles RBAC ({@code ADR-002}).
 * El controlador interactúa con este servicio mediante DTOs y el servicio delega la persistencia en {@link UsuarioDao}.
 */
@Service
public class UsuarioService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioService.class);

   //Inyectamos las interfaces (DAO de persistencia y PasswordEncoder de Spring Security)
    private final UsuarioDao usuarioDao;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioDao usuarioDao, PasswordEncoder passwordEncoder){
        this.usuarioDao = usuarioDao;
        this.passwordEncoder = passwordEncoder;

    }

    /**
     * Procesa la autenticación de un usuario a partir de las credenciales:
     * 1. Busca el usuario por email en PostgreSQL.
     * 2. Verifica el hash BCrypt mediante {@link PasswordEncoder} de Spring Security.
     * 3. Comprueba que la cuenta esté activa ({@link Usuario#isActivo()}).
     * 4. Transforma la entidad a {@link UsuarioResponseDto} excluyendo el hash de contraseña.
     * 5. Registra el evento de auditoría (exitoso o fallido) sin exponer contraseñas.
     *
     * @param loginDto credenciales recibidas en {@code POST /api/v1/auth/login}.
     * @return {@link Optional} con el DTO del usuario autenticado, o vacío si las credenciales no son válidas.
     */
    public Optional<UsuarioResponseDto> autenticar(LoginRequestDto loginDto) {
        Optional<UsuarioResponseDto> resultado = usuarioDao.findByEmail(loginDto.email())
            .filter(usuario -> passwordEncoder.matches(loginDto.password(),
            usuario.getPasswordHash()))
            .filter(Usuario::isActivo)
            .map(UsuarioResponseDto::desdeModelo);

        resultado.ifPresentOrElse(
            u->log.info("AUDITORÍA [LOGIN_EXITOSO] - Usuario: '{}' | Email: '{}' | " +
                "Rol: '{}' ",
                u.nombreUsuario(), u.email(), u.rol()),
            ()-> log.warn("AUDITORÍA [LOGIN_FALLIDO] - Credenciales inválidas o cuenta inactiva para: '{}' ",
                loginDto.email())
        );

        return resultado;
    }


    /**
     * Valida si el usuario posee el rol requerido ({@code ADMIN}, {@code ANALYST} o {@code VIEWER})
     * ignorando diferencias de mayúsculas y minúsculas.
     *
     * @param usuario DTO del usuario autenticado a evaluar.
     * @param rolEsperado nombre del rol requerido.
     * @return {@code true} si el usuario no es nulo y coincide con el rol esperado.
     */
    public boolean tieneRol(UsuarioResponseDto usuario, String rolEsperado) {
        return Optional.ofNullable(usuario)
                .map(UsuarioResponseDto::rol)
                .filter(rol -> rol.equalsIgnoreCase(rolEsperado))
                .isPresent();
    }
}
