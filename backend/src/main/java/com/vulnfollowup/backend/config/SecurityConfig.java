package com.vulnfollowup.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuración central de seguridad HTTP y control de acceso basado en roles (RBAC, ADR-002).
 * <p>
 * Combina autenticación HTTP Basic sobre el canal HTTPS (8443), política sin estado ({@code STATELESS}),
 * reglas CORS flexibles para entornos locales/despliegue y autorización estricta por ruta y verbo HTTP
 * para los perfiles {@code ADMIN}, {@code ANALYST} y {@code VIEWER} cargados desde PostgreSQL.
 * </p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Define el codificador de contraseñas basado en BCrypt (coste 12, alineado con los hashes de la semilla S001).
     * Spring Security lo enlaza automáticamente con {@link CustomUserDetailsService}.
     *
     * @return instancia {@link PasswordEncoder} configurada con BCrypt de coste 12.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * Define la cadena de filtros de seguridad HTTP para la API REST:
     * <ol>
     *   <li>Aplica CORS delegando en {@link #corsConfigurationSource(List)} y desactiva CSRF por tratarse de una API stateless.</li>
     *   <li>Configura sesiones {@code STATELESS} y autenticación {@code httpBasic} (devuelve {@code 401} si faltan credenciales válidas).</li>
     *   <li>Aplica las reglas RBAC de más específica a más general y deniega por defecto cualquier ruta no contemplada ({@code denyAll}).</li>
     * </ol>
     *
     * @param http constructor de seguridad web HTTP proporcionado por Spring Security.
     * @return cadena de filtros compilada para proteger los endpoints REST.
     * @throws Exception si ocurre algún error al construir la configuración de seguridad HTTP.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
            .cors(Customizer.withDefaults())
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .httpBasic(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth

                // 1. Rutas públicas
                .requestMatchers(HttpMethod.GET, "/api/v1/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                .requestMatchers("/error").permitAll()

                // 2. Solo ADMIN
                .requestMatchers(HttpMethod.POST,
                    "/api/v1/proveedores/**",
                    "/api/v1/contratos/**",
                    "/api/v1/activos/**",
                    "/api/v1/vulnerabilidades/**",
                    "/api/v1/importaciones/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT,
                    "/api/v1/proveedores/**",
                    "/api/v1/contratos/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE,
                    "/api/v1/proveedores/**",
                    "/api/v1/contratos/**",
                    "/api/v1/activos/**").hasRole("ADMIN")

                // 3. ADMIN y ANALYST
                .requestMatchers(HttpMethod.PUT, "/api/v1/activos/**").hasAnyRole("ADMIN", "ANALYST")
                .requestMatchers(HttpMethod.POST,
                    "/api/v1/hallazgos/**",
                    "/api/v1/remediaciones/**",
                    "/api/v1/comentarios/**",
                    "/api/v1/evidencias/**",
                    "/api/v1/informes/**").hasAnyRole("ADMIN", "ANALYST")
                .requestMatchers(HttpMethod.PATCH,
                    "/api/v1/hallazgos/**",
                    "/api/v1/remediaciones/**").hasAnyRole("ADMIN", "ANALYST")

                // 4. Lectura para todos los perfiles autenticados
                .requestMatchers(HttpMethod.GET, "/api/v1/**").hasAnyRole("ADMIN", "ANALYST", "VIEWER")

                // 5. Denegar por defecto cualquier otra ruta o verbo HTTP
                .anyRequest().denyAll()
            )
            .build();
    }

    /**
     * Configura la política CORS bajo {@code /api/**} usando patrones de origen configurables
     * mediante {@code app.cors.allowed-origins} (http/https en cualquier puerto local por defecto),
     * evitando puertos rígidos y evitando el comodín inseguro {@code *}.
     *
     * @param allowedOrigins lista de patrones de origen permitidos para peticiones cross-origin.
     * @return fuente de configuración CORS registrada sobre las rutas de la API.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:[*],https://localhost:[*],http://127.0.0.1:[*],https://127.0.0.1:[*]}")
            List<String> allowedOrigins) {

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);

        return source;
    }
}
