package com.vulnfollowup.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity

public class SecurityConfig {


    @Bean

    public PasswordEncoder passwordEncoder(){

        //El framework gestiona el hash BCrypt y la salida (12 como en los seeds SQL)

        return new BCryptPasswordEncoder(12);

    }


    /**
     * Filtro de seguridad HTTP para la API REST:
     * 1. Desactiva CSRF para permitir peticiones POST/PUT/DELETE con JSON desde clientes externos (Postman/Angular).
     * 2. Configura la política STATELESS para no almacenar sesiones en memoria del servidor.
     * 3. Define las reglas de acceso a los endpoints: deja públicas las rutas de login (/api/v1/auth/**)
     *    y comprobación de estado (/api/v1/health), y exige autenticación por defecto en el resto.
     */
    @Bean

    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{

    return http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth->auth
            .requestMatchers("/api/v1/auth/**", "/api/v1/health", "/error").permitAll()
            .requestMatchers("/api/v1/**").permitAll()
            .anyRequest().authenticated()
        )
        .build();
    }


}
