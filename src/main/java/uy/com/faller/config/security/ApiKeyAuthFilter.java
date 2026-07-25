package uy.com.faller.config.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import uy.com.faller.config.exception.ErrorResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Filtro de seguridad personalizado para autenticación mediante API Key.
 * Intercepta las solicitudes HTTP entrantes y valida la presencia y coincidencia
 * de la cabecera 'X-API-KEY'.
 *
 * <p>Deliberadamente no se anota como {@code @Component}: Spring Boot registra de forma automática
 * cualquier {@code Filter} expuesto como bean en la cadena de filtros del servlet, con lo que este
 * filtro quedaría duplicado fuera del control de {@code SecurityConfig}. Se instancia desde la
 * propia configuración de seguridad.</p>
 */
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-KEY";

    /** Documentación viva y sonda de salud: consultables sin credenciales. */
    private static final Set<String> PUBLIC_PATHS = Set.of("/swagger-ui.html", "/actuator/health");
    private static final Set<String> PUBLIC_PATH_PREFIXES = Set.of("/v3/api-docs", "/swagger-ui");

    private final byte[] expectedApiKey;
    private final ObjectMapper objectMapper;

    public ApiKeyAuthFilter(String expectedApiKey, ObjectMapper objectMapper) {
        this.expectedApiKey = expectedApiKey.getBytes(StandardCharsets.UTF_8);
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return PUBLIC_PATHS.contains(path)
                || PUBLIC_PATH_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!matchesExpectedKey(request.getHeader(API_KEY_HEADER))) {
            writeUnauthorized(response);
            return;
        }

        // Si la clave es válida, registramos una autenticación válida en el contexto de seguridad de Spring.
        // Se asume un rol genérico/vacío al no requerir control de acceso basado en roles detallados (RBAC) en este nivel.
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "api-key-client",
                null,
                AuthorityUtils.NO_AUTHORITIES
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    /**
     * Comparación en tiempo constante: una comparación de String corta en el primer byte distinto
     * y filtra información de la clave por diferencias de temporización.
     */
    private boolean matchesExpectedKey(String candidateApiKey) {
        if (candidateApiKey == null) {
            return false;
        }
        return MessageDigest.isEqual(candidateApiKey.getBytes(StandardCharsets.UTF_8), expectedApiKey);
    }

    /**
     * Emite el mismo contrato de error que el resto de la API en lugar de un JSON ad hoc.
     */
    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                HttpStatus.UNAUTHORIZED.value(),
                HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                "API Key inválida o ausente en el header X-API-KEY",
                List.of()
        );

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
