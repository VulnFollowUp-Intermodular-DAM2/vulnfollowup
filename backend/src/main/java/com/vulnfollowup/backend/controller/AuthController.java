package com.vulnfollowup.backend.controller;


import com.vulnfollowup.backend.dto.LoginRequestDto;
import com.vulnfollowup.backend.dto.UsuarioResponseDto;
import com.vulnfollowup.backend.servicio.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para la autenticación de usuarios.
 * Recibe LoginRequestDto validado con @Valid, delega en UsuarioService
 * y devuelve 200 OK con UsuarioResponseDto o 401 Unauthorized si falla.
 */

@RestController
@RequestMapping("/api/v1/auth")

public class AuthController {

    private final UsuarioService usuarioService;

    /**
     * Constructor con inyección del servicio de autenticación de usuarios.
     *
     * @param usuarioService servicio de dominio encargado de verificar credenciales y estado activo.
     */
    public AuthController(UsuarioService usuarioService){
        this.usuarioService = usuarioService;
    }

    /**
     * Autentica a un usuario mediante correo y contraseña ({@code POST /api/v1/auth/login}).
     * <p>
     * Endpoint público empleado por el cliente para validar credenciales contra los hashes BCrypt
     * almacenados en PostgreSQL y obtener el perfil y rol RBAC asignado.
     * </p>
     *
     * @param loginDto credenciales de inicio de sesión validadas con Bean Validation.
     * @return respuesta {@code 200 OK} con {@link UsuarioResponseDto}, o {@code 401 Unauthorized} si son inválidas o la cuenta está inactiva.
     */
    @PostMapping("/login")
    public ResponseEntity<UsuarioResponseDto> login(@Valid @RequestBody LoginRequestDto loginDto){
        return usuarioService.autenticar(loginDto)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED). build());
    }
}
