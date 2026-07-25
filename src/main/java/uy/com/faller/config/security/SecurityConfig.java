package uy.com.faller.config.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración de seguridad de Spring Security para el servicio de notificaciones.
 * Define la cadena de filtros de seguridad, políticas de sesión sin estado (stateless)
 * y el registro del filtro personalizado de API Key.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final String apiKey;
    private final ObjectMapper objectMapper;

    public SecurityConfig(
            @Value("${app.security.api-key}") String apiKey,
            ObjectMapper objectMapper
    ) {
        this.apiKey = apiKey;
        this.objectMapper = objectMapper;
    }

    /**
     * Define la cadena de filtros de seguridad.
     * Deshabilita CSRF, configura la política de sesión sin estado y asegura que
     * todas las solicitudes requieran autenticación a través del filtro de API Key.
     *
     * <p>El despacho interno hacia {@code /error} se permite explícitamente: la cadena de Spring
     * Security también se aplica al {@link DispatcherType#ERROR} y, como en ese punto el contexto
     * de seguridad ya fue limpiado, cualquier error terminaría respondiendo 403 sin cuerpo en lugar
     * del código y el detalle reales.</p>
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/actuator/health"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        new ApiKeyAuthFilter(apiKey, objectMapper),
                        UsernamePasswordAuthenticationFilter.class
                )
                .build();
    }
}
