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


//Capa de logica de negocio para la gestion y autenticación de usuarios
// El controller interactura con este Service usando DTOs, y el service delega la persistencia en UsuarioDAO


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
     * 2. Verifica el hash BCrypt mediante PasswordEncoder de Spring Security.
     * 3. Comprueba que la cuenta esté activa (Usuario::isActivo).
     * 4. Transforma la entidad a UsuarioResponseDto (excluyendo el passwordHash).
     * 5. Registra el evento de auditoría (exitoso o fallido) sin exponer contraseñas.
     */

    public Optional<UsuarioResponseDto> autenticar(LoginRequestDto loginDto){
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
     * Valida si el usuario autenticado posee el rol requerido (ADMIN, ANALYST o VIEWER)
     * en un único método funcional sin duplicar código.
     */
public boolean tieneRol(UsuarioResponseDto usuario, String rolEsperado){

    return Optional.ofNullable(usuario)
        .map(UsuarioResponseDto::rol)
        .filter(rol->rol.equalsIgnoreCase(rolEsperado))
        .isPresent();
}











}
