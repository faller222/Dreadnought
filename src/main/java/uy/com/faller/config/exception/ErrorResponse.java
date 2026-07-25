package uy.com.faller.config.exception;

import java.time.Instant;
import java.util.List;

/**
 * Record que define la estructura estándar de respuesta para errores de la API.
 * Proporciona un formato JSON predecible e informativo para los clientes de la API,
 * cumpliendo con buenas prácticas de diseño de APIs RESTful.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        List<FieldErrorDetail> errors
) {
    /**
     * Detalle específico de un error de validación sobre un campo del payload de entrada.
     */
    public record FieldErrorDetail(String field, String message) {
    }
}
