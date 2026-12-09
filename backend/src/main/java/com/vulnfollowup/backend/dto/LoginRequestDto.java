package com.vulnfollowup.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO inmutable de entrada para la autenticación de usuarios ({@code POST /api/v1/auth/login}).
 * Valida la presencia y el formato de las credenciales enviadas en el cuerpo JSON.
 *
 * @param email correo electrónico del usuario registrado.
 * @param password contraseña en texto claro transmitida sobre HTTPS para verificar su hash BCrypt.
 */
public record LoginRequestDto(
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El formato del email no es válido")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        String password
) {
}




